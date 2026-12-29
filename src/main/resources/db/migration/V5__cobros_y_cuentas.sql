-- Vencimientos, cobros y contraseñas (ADR-015).

-- Días desde la expedición hasta el vencimiento. NULL: la factura no lo dice, como todas las anteriores a esta versión.
ALTER TABLE factura ADD COLUMN dias_pago int CHECK (dias_pago BETWEEN 0 AND 365);

-- Un cobro no forma parte de la factura ni de sus registros: por eso se puede quitar si se anotó mal.
-- En negativo, es dinero devuelto al cliente.
CREATE TABLE cobro (
  id         uuid PRIMARY KEY,
  empresa_id uuid NOT NULL REFERENCES empresa,
  factura_id uuid NOT NULL,
  fecha      date NOT NULL,
  importe    numeric(14,2) NOT NULL CHECK (importe <> 0),
  medio      varchar(20)   NOT NULL CHECK (medio IN ('TRANSFERENCIA', 'TARJETA', 'EFECTIVO', 'BIZUM', 'DOMICILIACION', 'OTRO')),
  anotado    timestamptz   NOT NULL,
  FOREIGN KEY (empresa_id, factura_id) REFERENCES factura (empresa_id, id)
);
CREATE INDEX ON cobro (empresa_id, factura_id);
ALTER TABLE cobro ENABLE ROW LEVEL SECURITY;
ALTER TABLE cobro FORCE ROW LEVEL SECURITY;
CREATE POLICY por_empresa ON cobro USING (empresa_id = empresa_activa()) WITH CHECK (empresa_id = empresa_activa());
GRANT SELECT, INSERT, DELETE ON cobro TO huella_app;

-- Lo que queda por cobrar de cada factura en vigor. La rectificativa no se cobra aparte: ajusta el saldo de la que corrige.
-- security_invoker: la RLS se aplica con el rol que consulta, no con el dueño de la vista.
CREATE VIEW saldo WITH (security_invoker = true) AS
SELECT f.id AS factura_id, f.empresa_id,
       (f.a_pagar + COALESCE(r.a_pagar, 0) - COALESCE(c.cobrado, 0))::numeric(14,2) AS pendiente,
       COALESCE(c.cobrado, 0)::numeric(14,2) AS cobrado,
       f.fecha_expedicion + f.dias_pago AS vencimiento
  FROM factura f
  JOIN serie s ON s.empresa_id = f.empresa_id AND s.id = f.serie_id
  LEFT JOIN factura r ON r.empresa_id = f.empresa_id AND r.rectificada_id = f.id AND r.estado = 'EMITIDA'
  LEFT JOIN (SELECT empresa_id, factura_id, sum(importe) AS cobrado FROM cobro GROUP BY empresa_id, factura_id) c
         ON c.empresa_id = f.empresa_id AND c.factura_id = f.id
 WHERE f.estado = 'EMITIDA' AND f.rectificada_id IS NULL AND s.tipo <> 'PRUEBAS';
GRANT SELECT ON saldo TO huella_app;

-- La base facturada cada mes, con las rectificativas restando. Sin anuladas ni series de pruebas.
CREATE VIEW facturado_mes WITH (security_invoker = true) AS
SELECT f.empresa_id, date_trunc('month', f.fecha_expedicion::timestamp)::date AS mes, sum(f.base)::numeric(16,2) AS base
  FROM factura f
  JOIN serie s ON s.empresa_id = f.empresa_id AND s.id = f.serie_id
 WHERE f.estado = 'EMITIDA' AND s.tipo <> 'PRUEBAS'
 GROUP BY f.empresa_id, date_trunc('month', f.fecha_expedicion::timestamp);
GRANT SELECT ON facturado_mes TO huella_app;

GRANT UPDATE (clave) ON usuario TO huella_app;
