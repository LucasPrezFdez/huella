-- Tipos de IVA de la península y Baleares (Ley 37/1992, arts. 90 y 91). Tabla global de solo lectura.
CREATE TABLE tipo_iva (
  id            smallint PRIMARY KEY,
  clase         varchar(20)  NOT NULL CHECK (clase IN ('GENERAL', 'REDUCIDO', 'SUPERREDUCIDO')),
  porcentaje    numeric(5,2) NOT NULL,
  vigente_desde date NOT NULL,
  vigente_hasta date,
  fuente        text NOT NULL,
  CHECK (vigente_hasta >= vigente_desde),
  -- Dos periodos de la misma clase no se pueden solapar. El rango de un solo valor evita instalar btree_gist.
  EXCLUDE USING gist (
    int4range(CASE clase WHEN 'GENERAL' THEN 1 WHEN 'REDUCIDO' THEN 2 ELSE 3 END,
              CASE clase WHEN 'GENERAL' THEN 1 WHEN 'REDUCIDO' THEN 2 ELSE 3 END, '[]') WITH &&,
    daterange(vigente_desde, vigente_hasta, '[]') WITH &&)
);
INSERT INTO tipo_iva VALUES
  (1, 'GENERAL',       21.00, '2012-09-01', NULL, 'Ley 37/1992, art. 90.Uno, redacción del RD-ley 20/2012'),
  (2, 'REDUCIDO',      10.00, '2012-09-01', NULL, 'Ley 37/1992, art. 91.Uno, redacción del RD-ley 20/2012'),
  (3, 'SUPERREDUCIDO',  4.00, '1995-01-01', NULL, 'Ley 37/1992, art. 91.Dos, redacción de la Ley 41/1994');
GRANT SELECT ON tipo_iva TO huella_app;

CREATE TABLE cliente (
  id            uuid PRIMARY KEY,
  empresa_id    uuid NOT NULL REFERENCES empresa,
  nif           varchar(9)   NOT NULL,
  nombre        varchar(120) NOT NULL,
  domicilio     varchar(200) NOT NULL,
  codigo_postal varchar(5)   NOT NULL,
  municipio     varchar(80)  NOT NULL,
  UNIQUE (empresa_id, id),
  UNIQUE (empresa_id, nif)
);

CREATE TABLE producto (
  id         uuid PRIMARY KEY,
  empresa_id uuid NOT NULL REFERENCES empresa,
  nombre     varchar(250)  NOT NULL,
  precio     numeric(18,6) NOT NULL CHECK (precio >= 0),
  clase_iva  varchar(20)   NOT NULL CHECK (clase_iva IN ('GENERAL', 'REDUCIDO', 'SUPERREDUCIDO')),
  UNIQUE (empresa_id, id)
);

CREATE TABLE serie (
  id         uuid PRIMARY KEY,
  empresa_id uuid NOT NULL REFERENCES empresa,
  codigo     varchar(10) NOT NULL CHECK (codigo ~ '^[A-Z0-9]{1,10}$'),
  tipo       varchar(30) NOT NULL
    CHECK (tipo IN ('ORDINARIA', 'SIMPLIFICADA', 'RECTIFICATIVA', 'RECTIFICATIVA_SIMPLIFICADA', 'PRUEBAS')),
  UNIQUE (empresa_id, id),
  UNIQUE (empresa_id, codigo),
  CHECK ((tipo = 'PRUEBAS') = (codigo LIKE 'PRU%'))
);

CREATE TABLE contador_serie (
  empresa_id   uuid NOT NULL,
  serie_id     uuid NOT NULL,
  anio         int  NOT NULL,
  ultimo       int  NOT NULL,
  ultima_fecha date NOT NULL,
  PRIMARY KEY (empresa_id, serie_id, anio),
  FOREIGN KEY (empresa_id, serie_id) REFERENCES serie (empresa_id, id)
);

-- Una fila por empresa. Emitir y anular la bloquean lo primero (ADR-005). Los registros llegan en la migración siguiente.
CREATE TABLE cadena (
  empresa_id uuid PRIMARY KEY REFERENCES empresa
);

CREATE TABLE factura (
  id                uuid PRIMARY KEY,
  empresa_id        uuid NOT NULL REFERENCES empresa,
  version           int  NOT NULL,
  estado            varchar(10) NOT NULL CHECK (estado IN ('BORRADOR', 'DESCARTADA', 'EMITIDA', 'ANULADA')),
  tipo              varchar(2)  NOT NULL CHECK (tipo IN ('F1', 'F2', 'R1', 'R4', 'R5')),
  serie_id          uuid NOT NULL,
  cliente_id        uuid,
  creada            timestamptz NOT NULL,
  fecha_operacion   date,
  retencion         numeric(5,2) NOT NULL CHECK (retencion IN (0, 7, 15)),
  rectificada_id    uuid,
  motivo            varchar(250),
  base              numeric(14,2) NOT NULL,
  cuota             numeric(14,2) NOT NULL,
  total             numeric(14,2) NOT NULL,
  importe_retencion numeric(14,2) NOT NULL,
  a_pagar           numeric(14,2) NOT NULL,
  -- Desde aquí, solo al emitir. Los datos del emisor y del cliente se copian: son los de ese día.
  anio              int,
  numero            int,
  num_serie         varchar(60),
  fecha_expedicion  date,
  emisor_nif        varchar(9),
  emisor_nombre     varchar(120),
  emisor_direccion  varchar(300),
  cliente_nif       varchar(9),
  cliente_nombre    varchar(120),
  cliente_direccion varchar(300),
  UNIQUE (empresa_id, id),
  UNIQUE (empresa_id, num_serie),
  UNIQUE (empresa_id, serie_id, anio, numero),
  FOREIGN KEY (empresa_id, serie_id) REFERENCES serie (empresa_id, id),
  FOREIGN KEY (empresa_id, cliente_id) REFERENCES cliente (empresa_id, id),
  FOREIGN KEY (empresa_id, rectificada_id) REFERENCES factura (empresa_id, id),
  CHECK ((estado IN ('EMITIDA', 'ANULADA')) = (num_serie IS NOT NULL)),
  CHECK (num_serie IS NULL OR (numero IS NOT NULL AND anio IS NOT NULL AND fecha_expedicion IS NOT NULL
         AND emisor_nif IS NOT NULL AND emisor_nombre IS NOT NULL AND emisor_direccion IS NOT NULL)),
  CHECK ((tipo IN ('R1', 'R4', 'R5')) = (rectificada_id IS NOT NULL))
);
CREATE INDEX ON factura (empresa_id, creada DESC);
CREATE INDEX ON factura (empresa_id, fecha_expedicion);
-- Una sola rectificativa por factura, también con dos peticiones a la vez.
CREATE UNIQUE INDEX una_rectificativa_por_factura ON factura (empresa_id, rectificada_id)
  WHERE rectificada_id IS NOT NULL AND estado IN ('BORRADOR', 'EMITIDA');

CREATE TABLE linea_factura (
  empresa_id  uuid NOT NULL,
  factura_id  uuid NOT NULL,
  orden       int  NOT NULL,
  descripcion varchar(250)  NOT NULL,
  cantidad    numeric(15,3) NOT NULL,
  precio      numeric(18,6) NOT NULL,
  descuento   numeric(5,2)  NOT NULL CHECK (descuento BETWEEN 0 AND 100),
  tipo_iva    numeric(5,2)  NOT NULL,
  importe     numeric(14,2) NOT NULL,
  PRIMARY KEY (factura_id, orden),
  FOREIGN KEY (empresa_id, factura_id) REFERENCES factura (empresa_id, id)
);

-- Una factura emitida no cambia, salvo para pasar a anulada. Lo impide la base de datos, no solo la API.
CREATE FUNCTION proteger_factura() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
  IF OLD.estado = 'BORRADOR' THEN
    RETURN NEW;
  END IF;
  IF OLD.estado = 'EMITIDA' AND NEW.estado = 'ANULADA'
     AND to_jsonb(NEW) - 'estado' - 'version' = to_jsonb(OLD) - 'estado' - 'version' THEN
    RETURN NEW;
  END IF;
  RAISE EXCEPTION 'Una factura que no es un borrador no se puede modificar';
END $$;
CREATE TRIGGER proteger_factura BEFORE UPDATE ON factura FOR EACH ROW EXECUTE FUNCTION proteger_factura();

CREATE FUNCTION proteger_lineas() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
  IF (SELECT estado FROM factura WHERE id = COALESCE(NEW.factura_id, OLD.factura_id)) <> 'BORRADOR' THEN
    RAISE EXCEPTION 'Las líneas de una factura que no es un borrador no se pueden modificar';
  END IF;
  RETURN COALESCE(NEW, OLD);
END $$;
CREATE TRIGGER proteger_lineas BEFORE INSERT OR UPDATE OR DELETE ON linea_factura
  FOR EACH ROW EXECUTE FUNCTION proteger_lineas();

DO $$
DECLARE t text;
BEGIN
  FOREACH t IN ARRAY ARRAY['cliente', 'producto', 'serie', 'contador_serie', 'cadena', 'factura', 'linea_factura'] LOOP
    EXECUTE format('ALTER TABLE %I ENABLE ROW LEVEL SECURITY', t);
    EXECUTE format('ALTER TABLE %I FORCE ROW LEVEL SECURITY', t);
    EXECUTE format('CREATE POLICY por_empresa ON %I USING (empresa_id = empresa_activa()) WITH CHECK (empresa_id = empresa_activa())', t);
  END LOOP;
END $$;
GRANT SELECT, INSERT ON serie TO huella_app;
GRANT SELECT, INSERT, UPDATE ON cliente, producto, contador_serie, cadena, factura TO huella_app;
GRANT SELECT, INSERT, UPDATE, DELETE ON linea_factura TO huella_app;
