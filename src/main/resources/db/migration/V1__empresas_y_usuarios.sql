-- Tablas globales: no llevan RLS y solo las usa el módulo empresas (ADR-004).
CREATE TABLE empresa (
  id                 uuid PRIMARY KEY,
  nif                varchar(9)   NOT NULL UNIQUE,
  razon_social       varchar(120) NOT NULL,
  domicilio          varchar(200) NOT NULL,
  codigo_postal      varchar(5)   NOT NULL,
  municipio          varchar(80)  NOT NULL,
  numero_instalacion varchar(100) NOT NULL UNIQUE,
  -- Actividad del art. 4.2 del RD 1619/2012: sube el límite de las simplificadas de 400 a 3000 euros.
  actividad_minorista boolean NOT NULL DEFAULT false
);

CREATE TABLE usuario (
  id     uuid PRIMARY KEY,
  correo varchar(254) NOT NULL UNIQUE CHECK (correo = lower(correo)),
  nombre varchar(120) NOT NULL,
  clave  varchar(200) NOT NULL
);

CREATE TABLE pertenencia (
  usuario_id uuid NOT NULL REFERENCES usuario,
  empresa_id uuid NOT NULL REFERENCES empresa,
  rol        varchar(20) NOT NULL CHECK (rol IN ('ADMINISTRADOR', 'FACTURACION', 'CONSULTA')),
  PRIMARY KEY (usuario_id, empresa_id)
);
CREATE INDEX ON pertenencia (empresa_id);

GRANT SELECT, INSERT ON empresa, usuario TO huella_app;
GRANT UPDATE (razon_social, domicilio, codigo_postal, municipio) ON empresa TO huella_app;
GRANT SELECT, INSERT, UPDATE, DELETE ON pertenencia TO huella_app;

-- Sin empresa fijada devuelve NULL: cero filas al leer y un error al escribir.
CREATE FUNCTION empresa_activa() RETURNS uuid LANGUAGE sql STABLE
  AS $$ SELECT NULLIF(current_setting('huella.empresa_id', true), '')::uuid $$;

CREATE TABLE evento_auditoria (
  id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  empresa_id uuid         NOT NULL REFERENCES empresa,
  cuando     timestamptz  NOT NULL,
  usuario    varchar(254) NOT NULL,
  accion     varchar(60)  NOT NULL,
  detalle    text         NOT NULL
);
CREATE INDEX ON evento_auditoria (empresa_id, id DESC);
ALTER TABLE evento_auditoria ENABLE ROW LEVEL SECURITY;
ALTER TABLE evento_auditoria FORCE ROW LEVEL SECURITY;
CREATE POLICY por_empresa ON evento_auditoria
  USING (empresa_id = empresa_activa()) WITH CHECK (empresa_id = empresa_activa());
GRANT SELECT, INSERT ON evento_auditoria TO huella_app;
