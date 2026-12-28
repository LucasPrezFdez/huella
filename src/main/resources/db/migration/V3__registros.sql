-- Registros de facturación (ADR-007 y ADR-013). El XML es el registro; las demás columnas son copias para buscar.
ALTER TABLE cadena
  ADD COLUMN posicion int      NOT NULL DEFAULT 0,
  ADD COLUMN sello    char(64) NOT NULL DEFAULT repeat('0', 64);

CREATE TABLE registro (
  id               uuid PRIMARY KEY,
  empresa_id       uuid NOT NULL REFERENCES empresa,
  posicion         int  NOT NULL CHECK (posicion > 0),
  tipo             varchar(9)  NOT NULL CHECK (tipo IN ('ALTA', 'ANULACION')),
  factura_id       uuid NOT NULL,
  num_serie        varchar(60) NOT NULL,
  fecha_expedicion date        NOT NULL,
  generado         varchar(25) NOT NULL, -- FechaHoraHusoGenRegistro, tal como va en el XML y en la huella
  huella           char(64)    NOT NULL,
  xml              text        NOT NULL,
  sello            char(64)    NOT NULL,
  UNIQUE (empresa_id, posicion),
  UNIQUE (empresa_id, factura_id, tipo),
  FOREIGN KEY (empresa_id, factura_id) REFERENCES factura (empresa_id, id)
);
ALTER TABLE registro ENABLE ROW LEVEL SECURITY;
ALTER TABLE registro FORCE ROW LEVEL SECURITY;
CREATE POLICY por_empresa ON registro USING (empresa_id = empresa_activa()) WITH CHECK (empresa_id = empresa_activa());
GRANT SELECT, INSERT ON registro TO huella_app;

CREATE FUNCTION proteger_registro() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
  RAISE EXCEPTION 'Un registro de facturación no se puede modificar ni borrar';
END $$;
CREATE TRIGGER proteger_registro BEFORE UPDATE OR DELETE OR TRUNCATE ON registro
  FOR EACH STATEMENT EXECUTE FUNCTION proteger_registro();
