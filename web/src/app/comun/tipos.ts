// Las formas que usa la interfaz. El contrato completo está en docs/openapi.json.
// Los importes son texto con dos decimales: aquí nunca se convierten en `number`.

export type Rol = 'ADMINISTRADOR' | 'FACTURACION' | 'CONSULTA';
export type EstadoFactura = 'BORRADOR' | 'DESCARTADA' | 'EMITIDA' | 'ANULADA';
export type TipoFactura = 'F1' | 'F2' | 'R1' | 'R4' | 'R5';
export type TipoSerie = 'ORDINARIA' | 'SIMPLIFICADA' | 'RECTIFICATIVA' | 'RECTIFICATIVA_SIMPLIFICADA' | 'PRUEBAS';
export type ClaseIva = 'GENERAL' | 'REDUCIDO' | 'SUPERREDUCIDO';

export type EstadoCobro = 'PENDIENTE' | 'PARCIAL' | 'VENCIDA' | 'COBRADA' | 'SALDADA' | 'A_DEVOLVER';
export type MedioDeCobro = 'TRANSFERENCIA' | 'TARJETA' | 'EFECTIVO' | 'BIZUM' | 'DOMICILIACION' | 'OTRO';

export interface EmpresaConRol { id: string; razonSocial: string; nif: string; rol: Rol }
export interface DatosSesion { nombre: string; correo: string; variasEmpresas: boolean; empresas: EmpresaConRol[] }
export interface Empresa {
  id: string; nif: string; razonSocial: string; domicilio: string; codigoPostal: string; municipio: string; numeroInstalacion: string;
}
export interface UsuarioDeEmpresa { id: string; correo: string; nombre: string; rol: Rol }
export interface Pagina<T> { elementos: T[]; pagina: number; paginas: number; total: number }
export interface Cliente { id: string; nif: string; nombre: string; domicilio: string; codigoPostal: string; municipio: string }
export interface Producto { id: string; nombre: string; precio: string; claseIva: ClaseIva }
export interface TipoIva { clase: ClaseIva; porcentaje: string }
export interface Serie { id: string; codigo: string; tipo: TipoSerie }
export interface Totales {
  lineas: string[];
  desgloses: { tipoIva: string; base: string; cuota: string }[];
  base: string; cuota: string; total: string; retencion: string; aPagar: string;
}
export interface LineaFactura { descripcion: string; cantidad: string; precio: string; descuento: string; tipoIva: string; importe: string }
export interface Parte { nif: string; nombre: string; direccion: string }
export interface Referencia { id: string; numero: string | null; estado: EstadoFactura }
export interface FacturaResumen {
  id: string; estado: EstadoFactura; tipo: TipoFactura; numero: string | null; fechaExpedicion: string | null; serie: string;
  cliente: string | null; total: string; aPagar: string; vencimiento: string | null; cobro: EstadoCobro | null; pendiente: string | null;
}
export interface Factura {
  id: string; version: number; estado: EstadoFactura; tipo: TipoFactura; serieId: string; serie: string; numero: string | null;
  fechaExpedicion: string | null; fechaOperacion: string | null; diasPago: number | null; vencimiento: string | null; clienteId: string | null; cliente: Parte | null; emisor: Parte | null;
  retencion: string; motivo: string | null; rectifica: Referencia | null; rectificativa: Referencia | null; lineas: LineaFactura[]; totales: Totales;
}
export interface Cobro { id: string; fecha: string; importe: string; medio: MedioDeCobro }
/** Sin estado, la factura no se cobra: es una rectificativa, de pruebas o está anulada. */
export interface CobrosDeFactura { estado: EstadoCobro | null; pendiente: string | null; cobrado: string | null; vencimiento: string | null; cobros: Cobro[] }
export interface Suma { facturas: number; importe: string }
export interface Inicio {
  sinFacturas: boolean; meses: { mes: string; base: string }[]; esteAnio: string; cobradoEsteAnio: string; porCobrar: Suma; vencido: Suma; borradores: number;
  urgentes: { facturaId: string; numero: string; cliente: string | null; pendiente: string; vencimiento: string | null; estado: EstadoCobro }[];
}
/** Lo que suma todo lo que cumple unos filtros, no solo una página. `vencido` forma parte de `pendiente`. */
export interface Sumas { facturas: number; total: string; pendiente: string; vencido: string }
export interface SaldoDeCliente { clienteId: string; pendiente: string; vencido: string }
export interface Registro {
  id: string; posicion: number; tipo: 'ALTA' | 'ANULACION'; facturaId: string; numSerie: string; fechaExpedicion: string; generado: string; huella: string;
}
export interface Verificacion { correcta: boolean; registros: number; problemas: { posicion: number; numSerie: string; motivo: string }[] }
export interface FilaLibro {
  facturaId: string; fecha: string; numero: string; tipo: TipoFactura; anulada: boolean; nif: string; cliente: string; tipoIva: string; base: string; cuota: string;
}
export interface Libro { filas: FilaLibro[]; base: string; cuota: string; total: string; retencion: string }
export interface Evento { id: number; cuando: string; usuario: string; accion: string; detalle: string }
export interface Acerca {
  demo: boolean; conEjemplos: boolean; sistema: string; idSistema: string; version: string; soloVerifactu: string; multiOt: string; productor: { nombre: string; identificador: string } | null;
}

export const NOMBRE_ROL: Record<Rol, string> = { ADMINISTRADOR: 'Administrador', FACTURACION: 'Facturación', CONSULTA: 'Consulta' };
export const NOMBRE_ESTADO: Record<EstadoFactura, string> = { BORRADOR: 'Borrador', DESCARTADA: 'Descartada', EMITIDA: 'Emitida', ANULADA: 'Anulada' };
export const NOMBRE_COBRO: Record<EstadoCobro, string> = {
  PENDIENTE: 'Pendiente', PARCIAL: 'Cobrada en parte', VENCIDA: 'Vencida', COBRADA: 'Cobrada', SALDADA: 'Saldada', A_DEVOLVER: 'Por devolver',
};
export const NOMBRE_MEDIO: Record<MedioDeCobro, string> = {
  TRANSFERENCIA: 'Transferencia', TARJETA: 'Tarjeta', EFECTIVO: 'Efectivo', BIZUM: 'Bizum', DOMICILIACION: 'Domiciliación', OTRO: 'Otro',
};
export const NOMBRE_FACTURA: Record<TipoFactura, string> = {
  F1: 'Factura', F2: 'Factura simplificada', R1: 'Factura rectificativa', R4: 'Factura rectificativa', R5: 'Rectificativa simplificada',
};
export const NOMBRE_SERIE: Record<TipoSerie, string> = {
  ORDINARIA: 'Facturas completas', SIMPLIFICADA: 'Facturas simplificadas', RECTIFICATIVA: 'Rectificativas de completas',
  RECTIFICATIVA_SIMPLIFICADA: 'Rectificativas de simplificadas', PRUEBAS: 'De pruebas',
};
export const NOMBRE_IVA: Record<ClaseIva, string> = { GENERAL: 'General', REDUCIDO: 'Reducido', SUPERREDUCIDO: 'Superreducido' };
