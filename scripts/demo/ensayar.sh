#!/usr/bin/env bash
# Ensaya la demo pública en la CI, con lo que tendrá en Cloud Run y Neon: 1 CPU, 1 GB y un PostgreSQL sin superusuario.
#
#   bash scripts/demo/ensayar.sh <imagen de huella>
set -euo pipefail
cd "$(dirname "$0")/../.."
imagen=${1:?falta la imagen}
trap 'docker logs --tail 60 ensayo-app 2>&1 || true' ERR
trap 'docker rm -f ensayo-app ensayo-bd >/dev/null 2>&1 || true; docker network rm ensayo >/dev/null 2>&1 || true' EXIT

docker network create ensayo >/dev/null
docker run -d --name ensayo-bd --network ensayo -p 127.0.0.1:5433:5432 -e POSTGRES_PASSWORD=ensayo postgres:19 >/dev/null
until docker exec ensayo-bd pg_isready -q -h 127.0.0.1; do sleep 1; done
docker exec ensayo-bd psql -qU postgres -c "CREATE ROLE admin_demo LOGIN CREATEROLE CREATEDB BYPASSRLS PASSWORD 'ensayo'" -c 'CREATE DATABASE demo OWNER admin_demo'

preparar() { BD_ADMIN=postgresql://admin_demo:ensayo@127.0.0.1:5433/demo CLAVE_OWNER="$1" CLAVE_APP="$1" bash scripts/demo/base-de-datos.sh; }
arrancada() { until curl -fsS -o /dev/null http://127.0.0.1:8081/actuator/health/readiness 2>/dev/null; do
  [ $((SECONDS - desde)) -lt 170 ] || { echo 'No arranca'; return 1; }; sleep 0.5; done; }
arrancar() {
  docker rm -f ensayo-app >/dev/null 2>&1 || true
  desde=$SECONDS
  docker run -d --name ensayo-app --network ensayo --cpus 1 --memory 1g -p 127.0.0.1:8081:8080 \
    -e SPRING_PROFILES_ACTIVE=ejemplo -e SERVER_FORWARD_HEADERS_STRATEGY=native -e SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE=5 \
    -e SPRING_DATASOURCE_URL=jdbc:postgresql://ensayo-bd:5432/demo -e SPRING_DATASOURCE_USERNAME=huella_app -e SPRING_DATASOURCE_PASSWORD="$1" \
    -e SPRING_FLYWAY_URL=jdbc:postgresql://ensayo-bd:5432/demo -e SPRING_FLYWAY_USER=huella_owner -e SPRING_FLYWAY_PASSWORD="$1" \
    "$imagen" >/dev/null
  arrancada
}

echo '== Primera vez: crea el esquema y los datos'
preparar primera; arrancar primera; echo "Arranca en $((SECONDS - desde)) s"
echo '== En frío, con los datos ya puestos: lo que espera la primera visita'
docker stop ensayo-app >/dev/null; docker start ensayo-app >/dev/null; desde=$SECONDS; arrancada
echo "Arranca en $((SECONDS - desde)) s"
node scripts/demo/medir.mjs http://127.0.0.1:8081 $((60 - (SECONDS - desde)))
echo '== Vaciarla y cambiar las claves'
preparar segunda; arrancar segunda; node scripts/demo/medir.mjs http://127.0.0.1:8081

echo '== El freno distingue a dos visitantes detrás del mismo proxy'
entrar() { # dirección → código de respuesta
  local galletas; galletas=$(mktemp)
  curl -s -o /dev/null -c "$galletas" http://127.0.0.1:8081/api/sesion
  curl -s -o /dev/null -w '%{http_code}' -b "$galletas" -H "X-XSRF-TOKEN: $(awk '/XSRF-TOKEN/ {print $7}' "$galletas")" \
    -H "X-Forwarded-For: $1" -d correo=admin@ejemplo.test -d clave=mala http://127.0.0.1:8081/api/sesion
}
for _ in 1 2 3 4 5; do [ "$(entrar 203.0.113.1)" = 401 ]; done
[ "$(entrar 203.0.113.1)" = 429 ]
[ "$(entrar 203.0.113.2)" = 401 ]
echo 'Ensayo correcto.'
