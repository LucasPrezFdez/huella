-- Esquema mínimo para probar la numeración (ADR-003, ADR-004 y ADR-005).
CREATE FUNCTION empresa_activa() RETURNS uuid LANGUAGE sql STABLE
  AS $$ SELECT NULLIF(current_setting('huella.empresa_id', true), '')::uuid $$;

CREATE TABLE empresa (id uuid PRIMARY KEY);

CREATE TABLE serie (
  empresa_id uuid NOT NULL REFERENCES empresa,
  id         uuid NOT NULL,
  codigo     text NOT NULL,
  PRIMARY KEY (empresa_id, id),
  UNIQUE (empresa_id, codigo)
);
CREATE TABLE contador_serie (
  empresa_id   uuid NOT NULL,
  serie_id     uuid NOT NULL,
  anio         int  NOT NULL,
  ultimo       int  NOT NULL,
  ultima_fecha date NOT NULL,
  PRIMARY KEY (empresa_id, serie_id, anio),
  FOREIGN KEY (empresa_id, serie_id) REFERENCES serie
);
CREATE TABLE cabeza_cadena (empresa_id uuid PRIMARY KEY REFERENCES empresa);
CREATE TABLE factura (
  id         uuid PRIMARY KEY,
  empresa_id uuid NOT NULL,
  serie_id   uuid NOT NULL,
  anio       int  NOT NULL,
  numero     int  NOT NULL,
  UNIQUE (empresa_id, serie_id, anio, numero),
  FOREIGN KEY (empresa_id, serie_id) REFERENCES serie
);

DO $$
DECLARE t text;
BEGIN
  FOREACH t IN ARRAY ARRAY['serie', 'contador_serie', 'cabeza_cadena', 'factura'] LOOP
    EXECUTE format('ALTER TABLE %I ENABLE ROW LEVEL SECURITY', t);
    EXECUTE format('ALTER TABLE %I FORCE ROW LEVEL SECURITY', t);
    EXECUTE format('CREATE POLICY por_empresa ON %I USING (empresa_id = empresa_activa()) WITH CHECK (empresa_id = empresa_activa())', t);
  END LOOP;
END $$;

-- Solo para el test de control: enseña los huecos que deja una secuencia.
CREATE SEQUENCE secuencia_de_control;
GRANT USAGE ON SEQUENCE secuencia_de_control TO huella_app;

GRANT SELECT, INSERT ON empresa, serie, factura TO huella_app;
GRANT SELECT, INSERT, UPDATE ON contador_serie, cabeza_cadena TO huella_app;
