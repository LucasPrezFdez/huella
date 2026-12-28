-- Mover una línea de una factura emitida a un borrador también la cambia: hay que mirar de dónde sale y adónde va.
CREATE OR REPLACE FUNCTION proteger_lineas() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
  IF EXISTS (SELECT 1 FROM factura WHERE id IN (NEW.factura_id, OLD.factura_id) AND estado <> 'BORRADOR') THEN
    RAISE EXCEPTION 'Las líneas de una factura que no es un borrador no se pueden modificar';
  END IF;
  RETURN COALESCE(NEW, OLD);
END $$;
