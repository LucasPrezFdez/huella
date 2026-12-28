# Poner en marcha la demo pública

La demo corre en Cloud Run (Google) y guarda sus datos en Neon ([ADR-010](adr/010-despliegue-de-la-demo.md)). Todo se hace desde el navegador, sin instalar nada. La primera vez lleva alrededor de media hora.

**Cuesta 0 € mientras no pase del cupo gratuito.** Si lo pasa, Google cobra: la alerta avisa por correo, pero no corta el gasto.

## La primera vez

El código tiene que estar en `main`.

1. **Neon.** Crea una cuenta en <https://neon.com> y un proyecto en Fráncfort, con el plan gratuito y PostgreSQL 19 si lo ofrece. En «Connect», desactiva «Connection pooling» y deja la conexión a mano. Es una clave: no la pegues en GitHub ni en un chat.
2. **Google Cloud.** Crea una cuenta en <https://console.cloud.google.com>, que pide una tarjeta, y un proyecto solo para la demo con la facturación activada.
3. **Cloud Shell.** Ábrelo con el botón `>_` de arriba y ejecuta esto, con el identificador de tu proyecto. Te pedirá la conexión de Neon:

   ```sh
   gcloud config set project ID_DEL_PROYECTO
   git clone https://github.com/LucasPrezFdez/huella.git && cd huella
   bash scripts/demo/preparar.sh
   ```

4. **GitHub.** Crea las dos variables que escribe el guion al terminar. No son secretas.
5. **Desplegar.** En «Actions», «Demo», pulsa «Run workflow». Ensaya la imagen, la publica, espera a que se apague y mide lo que tarda la primera visita. Falla si pasa de un minuto.

## Comprobar a mano

- Falla la contraseña seis veces desde el ordenador: tiene que pedirte que esperes. Entra a la vez con el mismo usuario desde el móvil, **con datos y sin wifi**: tiene que dejarte. Si no, la aplicación no está viendo la dirección de cada visitante.

## Vaciarla

Cualquiera puede escribir en la demo. Para dejarla como el primer día, repite `bash scripts/demo/preparar.sh` y vuelve a lanzar «Demo». Mientras tanto no funciona.

## Quitarla

Borra el proyecto en Google Cloud y el de Neon. Con eso deja de existir y no puede costar nada.
