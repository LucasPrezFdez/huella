#!/usr/bin/env bash
# Prepara Google Cloud y Neon para la demo. Se ejecuta una vez en Cloud Shell, desde el navegador: ver docs/demo.md
# Repetirlo VACÍA la demo y cambia sus claves. Las claves se generan aquí y solo se guardan en Secret Manager.
set -euo pipefail
cd "$(dirname "$0")/../.."
REPO=LucasPrezFdez/huella
REGION=europe-west1 # Bélgica: precio de nivel 1 y cerca de Neon en Fráncfort
PROYECTO=$(gcloud config get-value project 2>/dev/null || true)
[ -n "$PROYECTO" ] || { echo 'Elige antes el proyecto: gcloud config set project ID'; exit 1; }
command -v psql >/dev/null || { echo 'Falta psql: sudo apt-get install -y postgresql-client'; exit 1; }
CUENTA=$(gcloud billing projects describe "$PROYECTO" --format='value(billingAccountName)')
[ -n "$CUENTA" ] || { echo "El proyecto $PROYECTO no tiene facturación activada"; exit 1; }

echo "Se va a preparar la demo en el proyecto $PROYECTO. Si ya existía, se borran sus datos."
read -rp 'Escribe «sí» para seguir: ' respuesta; [ "$respuesta" = sí ] || exit 1
read -rsp 'Pega la conexión de Neon, sin pooler (no se verá): ' BD_ADMIN; echo
case "$BD_ADMIN" in
  *-pooler*) echo 'Esa es la del pooler. En Neon, desactiva «Connection pooling» y copia la otra.'; exit 1;;
  postgresql://*@*/*) ;;
  *) echo 'No parece una conexión de Neon: empieza por postgresql://'; exit 1;;
esac
lugar=${BD_ADMIN##*@}; lugar=${lugar%%\?*} # servidor/base, sin usuario ni clave

numero=$(gcloud projects describe "$PROYECTO" --format='value(projectNumber)')
echo '1/6 Servicios de Google'
gcloud services enable run.googleapis.com artifactregistry.googleapis.com secretmanager.googleapis.com \
  iamcredentials.googleapis.com sts.googleapis.com billingbudgets.googleapis.com
echo '2/6 Alerta de gasto: avisa por correo, pero no corta'
gcloud billing budgets list --billing-account="${CUENTA#*/}" --format='value(displayName)' | grep -qx huella-demo ||
  gcloud billing budgets create --billing-account="${CUENTA#*/}" --display-name=huella-demo --budget-amount=1 \
    --filter-projects="projects/$PROYECTO" --threshold-rule=percent=0.5 --threshold-rule=percent=1.0

echo '3/6 Imágenes y cuentas de servicio'
gcloud artifacts repositories describe huella --location=$REGION >/dev/null 2>&1 ||
  gcloud artifacts repositories create huella --location=$REGION --repository-format=docker
politica=$(mktemp)
echo '[{"name":"borrar","action":{"type":"Delete"},"condition":{"olderThan":"1d"}},{"name":"ultimas","action":{"type":"Keep"},"mostRecentVersions":{"keepCount":2}}]' > "$politica"
gcloud artifacts repositories set-cleanup-policies huella --location=$REGION --policy="$politica" --no-dry-run >/dev/null
for c in huella-demo huella-despliegue; do
  gcloud iam service-accounts describe "$c@$PROYECTO.iam.gserviceaccount.com" >/dev/null 2>&1 || gcloud iam service-accounts create "$c"
done
DEMO=huella-demo@$PROYECTO.iam.gserviceaccount.com
DESPLIEGUE=huella-despliegue@$PROYECTO.iam.gserviceaccount.com
sleep 10 # una cuenta recién creada tarda en existir para los permisos

echo '4/6 Base de datos y sus claves'
CLAVE_OWNER=$(openssl rand -hex 32) CLAVE_APP=$(openssl rand -hex 32)
BD_ADMIN=$BD_ADMIN CLAVE_OWNER=$CLAVE_OWNER CLAVE_APP=$CLAVE_APP bash scripts/demo/base-de-datos.sh
guardar() {
  gcloud secrets delete "$1" --quiet >/dev/null 2>&1 || true
  printf %s "$2" | gcloud secrets create "$1" --replication-policy=user-managed --locations=$REGION --data-file=-
  gcloud secrets add-iam-policy-binding "$1" --member="serviceAccount:$DEMO" --role=roles/secretmanager.secretAccessor >/dev/null
}
guardar huella-bd-url "jdbc:postgresql://$lugar?sslmode=require&channelBinding=require"
guardar huella-bd-owner "$CLAVE_OWNER"
guardar huella-bd-app "$CLAVE_APP"

echo '5/6 Servicio público, de momento con la página de ejemplo de Google'
# Así GitHub solo necesita permiso para cambiar la versión, y no para decidir quién entra.
gcloud run services describe huella --region=$REGION >/dev/null 2>&1 ||
  gcloud run deploy huella --region=$REGION --image=us-docker.pkg.dev/cloudrun/container/hello --allow-unauthenticated \
    --service-account="$DEMO" --max-instances=1 --quiet

echo '6/6 Permiso para GitHub Actions, sin claves y solo desde main'
gcloud run services add-iam-policy-binding huella --region=$REGION --member="serviceAccount:$DESPLIEGUE" --role=roles/run.developer >/dev/null
gcloud iam service-accounts add-iam-policy-binding "$DEMO" --member="serviceAccount:$DESPLIEGUE" --role=roles/iam.serviceAccountUser >/dev/null
gcloud artifacts repositories add-iam-policy-binding huella --location=$REGION --member="serviceAccount:$DESPLIEGUE" --role=roles/artifactregistry.writer >/dev/null
gcloud iam workload-identity-pools describe github --location=global >/dev/null 2>&1 ||
  gcloud iam workload-identity-pools create github --location=global --display-name=GitHub
gcloud iam workload-identity-pools providers describe huella --location=global --workload-identity-pool=github >/dev/null 2>&1 ||
  gcloud iam workload-identity-pools providers create-oidc huella --location=global --workload-identity-pool=github \
    --issuer-uri=https://token.actions.githubusercontent.com \
    --attribute-mapping='google.subject=assertion.sub,attribute.repository=assertion.repository' \
    --attribute-condition="assertion.repository == '$REPO' && assertion.ref == 'refs/heads/main'"
gcloud iam service-accounts add-iam-policy-binding "$DESPLIEGUE" --role=roles/iam.workloadIdentityUser \
  --member="principalSet://iam.googleapis.com/projects/$numero/locations/global/workloadIdentityPools/github/attribute.repository/$REPO" >/dev/null

cat <<FIN

Listo. En GitHub, en Settings → Secrets and variables → Actions → Variables, crea estas dos. No son secretas:

  GCP_PROYECTO         $PROYECTO
  GCP_PROYECTO_NUMERO  $numero

Después, en Actions → Demo, pulsa «Run workflow».
FIN
