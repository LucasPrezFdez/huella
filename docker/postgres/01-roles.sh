#!/bin/sh
# Crea los dos roles del ADR-004. Lo usan el contenedor de los tests y el de Docker Compose.
#   huella_owner: dueño del esquema, solo para Flyway.
#   huella_app:   la aplicación. No es superusuario, no se salta la RLS y no es dueño de nada.
set -e
: "${HUELLA_OWNER_PASSWORD:?falta la contraseña de huella_owner}"
: "${HUELLA_APP_PASSWORD:?falta la contraseña de huella_app}"

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" \
  -v base="$POSTGRES_DB" -v clave_owner="$HUELLA_OWNER_PASSWORD" -v clave_app="$HUELLA_APP_PASSWORD" <<'SQL'
CREATE ROLE huella_owner LOGIN NOSUPERUSER NOBYPASSRLS PASSWORD :'clave_owner';
CREATE ROLE huella_app   LOGIN NOSUPERUSER NOBYPASSRLS PASSWORD :'clave_app';
CREATE SCHEMA huella AUTHORIZATION huella_owner;
GRANT USAGE ON SCHEMA huella TO huella_app;
ALTER ROLE huella_owner IN DATABASE :"base" SET search_path = huella;
ALTER ROLE huella_app   IN DATABASE :"base" SET search_path = huella;
SQL
