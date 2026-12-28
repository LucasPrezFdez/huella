#!/usr/bin/env bash
# Deja la base de datos de la demo vacía y con los dos roles del ADR-004. La aplicación la rellena al arrancar.
# BORRA lo que haya en el esquema huella. Funciona sin superusuario, que es lo que da Neon.
#
#   BD_ADMIN=postgresql://… CLAVE_OWNER=… CLAVE_APP=… bash scripts/demo/base-de-datos.sh
set -euo pipefail
: "${BD_ADMIN:?falta la conexión de administración}" "${CLAVE_OWNER:?falta la clave de huella_owner}" "${CLAVE_APP:?falta la clave de huella_app}"
export CLAVE_OWNER CLAVE_APP

psql "$BD_ADMIN" --quiet --no-psqlrc -v ON_ERROR_STOP=1 <<'SQL'
\getenv clave_owner CLAVE_OWNER
\getenv clave_app CLAVE_APP
SELECT NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'huella_owner') AS falta_owner,
       NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'huella_app') AS falta_app,
       current_database() AS base \gset
\if :falta_owner
  CREATE ROLE huella_owner LOGIN PASSWORD :'clave_owner';
\else
  ALTER ROLE huella_owner PASSWORD :'clave_owner';
\endif
\if :falta_app
  CREATE ROLE huella_app LOGIN PASSWORD :'clave_app';
\else
  ALTER ROLE huella_app PASSWORD :'clave_app';
\endif
-- Quien crea un rol no puede actuar en su nombre si no es superusuario: hace falta para darle el esquema.
GRANT huella_owner TO CURRENT_USER;
DROP SCHEMA IF EXISTS huella CASCADE;
GRANT CREATE ON DATABASE :"base" TO huella_owner;
SET ROLE huella_owner;
CREATE SCHEMA huella;
GRANT USAGE ON SCHEMA huella TO huella_app;
RESET ROLE;
REVOKE CREATE ON DATABASE :"base" FROM huella_owner;
ALTER ROLE huella_owner IN DATABASE :"base" SET search_path = huella;
ALTER ROLE huella_app   IN DATABASE :"base" SET search_path = huella;
SELECT coalesce(bool_or(rolsuper OR rolbypassrls OR rolcreaterole), true) AS sobra
  FROM pg_roles WHERE rolname IN ('huella_owner', 'huella_app') \gset
\if :sobra
  DO $$ BEGIN RAISE EXCEPTION 'Los roles de huella tienen más privilegios de la cuenta'; END $$;
\endif
SQL
echo "Base de datos lista."
