// huellas.mjs: reproduce las tres huellas de los ejemplos oficiales de VERI*FACTU y la del
// registro de ejemplo de la AEAT (caso 4, al final).
//
// Fuente: AEAT, «Detalle de las especificaciones técnicas para generación de la huella
// o hash de los registros de facturación», versión 0.1.2, de 27-08-2024
// (§3 datos de entrada, págs. 5-7; §5 datos de salida, pág. 9; §6 ejemplos, págs. 10-12).
// https://www.agenciatributaria.es/static_files/AEAT_Desarrolladores/EEDD/IVA/VERI-FACTU/Veri-Factu_especificaciones_huella_hash_registros.pdf
// El 14-12-2026 la página índice de la AEAT sigue enlazando la v0.1.2: no hay versión más reciente.
//
// Ejecutar:  node huellas.mjs     (probado con Node 24.21.0; solo usa node:crypto)
// Sale con código 0 si las cuatro huellas coinciden y con 1 si alguna falla.
//
// Estado: COMPROBADO el 14-12-2026 con Node v24.21.0: las tres cadenas y las tres huellas
// coinciden carácter a carácter con las del documento.

import { createHash } from 'node:crypto';

// Orden de los campos: §3 a) para el alta y §3 b) para la anulación (pág. 5).
const CAMPOS_ALTA = ['IDEmisorFactura', 'NumSerieFactura', 'FechaExpedicionFactura', 'TipoFactura',
  'CuotaTotal', 'ImporteTotal', 'Huella', 'FechaHoraHusoGenRegistro'];
const CAMPOS_ANULACION = ['IDEmisorFacturaAnulada', 'NumSerieFacturaAnulada',
  'FechaExpedicionFacturaAnulada', 'Huella', 'FechaHoraHusoGenRegistro'];

// Igual que String.trim() de Java, que es lo que usa el ejemplo del documento (pág. 8):
// quita al principio y al final los caracteres de código U+0000 a U+0020.
const recortar = (v) => (v ?? '').replace(/^[\u0000-\u0020]+|[\u0000-\u0020]+$/g, '');

// campo1=valor1&campo2=valor2&...; un campo vacío o ausente queda como «campo=» (págs. 6-7).
export const cadena = (campos, registro) =>
  campos.map((c) => `${c}=${recortar(registro[c])}`).join('&');

// SHA-256 sobre los bytes UTF-8; salida en hexadecimal, mayúsculas, 64 caracteres (págs. 4, 7 y 9).
export const huella = (texto) =>
  createHash('sha256').update(Buffer.from(texto, 'utf8')).digest('hex').toUpperCase();

// Primera posición en la que difieren dos textos, o -1 si son iguales.
function primeraDiferencia(a, b) {
  for (let i = 0; i < Math.max(a.length, b.length); i++) if (a[i] !== b[i]) return i;
  return -1;
}

// Datos copiados del documento. Las cadenas y las huellas salen partidas en varias líneas
// en el PDF; aquí van unidas, sin saltos de línea ni espacios.
const OFICIAL = {
  caso1: {
    cadena: 'IDEmisorFactura=89890001K&NumSerieFactura=12345678/G33&FechaExpedicionFactura=01-01-2024&TipoFactura=F1&CuotaTotal=12.35&ImporteTotal=123.45&Huella=&FechaHoraHusoGenRegistro=2024-01-01T19:20:30+01:00',
    huella: '3C464DAF61ACB827C65FDA19F352A4E3BDC2C640E9E9FC4CC058073F38F12F60',
  },
  caso2: {
    cadena: 'IDEmisorFactura=89890001K&NumSerieFactura=12345679/G34&FechaExpedicionFactura=01-01-2024&TipoFactura=F1&CuotaTotal=12.35&ImporteTotal=123.45&Huella=3C464DAF61ACB827C65FDA19F352A4E3BDC2C640E9E9FC4CC058073F38F12F60&FechaHoraHusoGenRegistro=2024-01-01T19:20:35+01:00',
    huella: 'F7B94CFD8924EDFF273501B01EE5153E4CE8F259766F88CF6ACB8935802A2B97',
  },
  caso3: {
    cadena: 'IDEmisorFacturaAnulada=89890001K&NumSerieFacturaAnulada=12345679/G34&FechaExpedicionFacturaAnulada=01-01-2024&Huella=F7B94CFD8924EDFF273501B01EE5153E4CE8F259766F88CF6ACB8935802A2B97&FechaHoraHusoGenRegistro=2024-01-01T19:20:40+01:00',
    huella: '177547C0D57AC74748561D054A9CEC14B4C4EA23D1BEFD6F2E69E3A388F90C68',
  },
};

let fallos = 0;
function comprobar(nombre, obtenido, esperado) {
  const i = primeraDiferencia(obtenido, esperado);
  if (i === -1) {
    console.log(`  OK     ${nombre} (${obtenido.length} caracteres)`);
  } else {
    fallos++;
    console.log(`  FALLO  ${nombre}: difieren en la posición ${i}`);
    console.log(`         obtenido: ${JSON.stringify(obtenido.slice(Math.max(0, i - 10), i + 20))}`);
    console.log(`         esperado: ${JSON.stringify(esperado.slice(Math.max(0, i - 10), i + 20))}`);
  }
}

// Caso 1 (§6.1, pág. 10): primer registro, alta, sin huella anterior.
const alta1 = {
  IDEmisorFactura: '89890001K', NumSerieFactura: '12345678/G33', FechaExpedicionFactura: '01-01-2024',
  TipoFactura: 'F1', CuotaTotal: '12.35', ImporteTotal: '123.45', Huella: '',
  FechaHoraHusoGenRegistro: '2024-01-01T19:20:30+01:00',
};
// Caso 2 (§6.2, pág. 11): alta encadenada; su Huella es la calculada en el caso 1.
const alta2 = {
  IDEmisorFactura: '89890001K', NumSerieFactura: '12345679/G34', FechaExpedicionFactura: '01-01-2024',
  TipoFactura: 'F1', CuotaTotal: '12.35', ImporteTotal: '123.45', Huella: null,
  FechaHoraHusoGenRegistro: '2024-01-01T19:20:35+01:00',
};
// Caso 3 (§6.3, pág. 12): anulación de la factura del caso 2; su Huella es la calculada en el caso 2.
const anulacion3 = {
  IDEmisorFacturaAnulada: '89890001K', NumSerieFacturaAnulada: '12345679/G34',
  FechaExpedicionFacturaAnulada: '01-01-2024', Huella: null,
  FechaHoraHusoGenRegistro: '2024-01-01T19:20:40+01:00',
};

const casos = [
  ['Caso 1 (alta, primer registro)', 'caso1', CAMPOS_ALTA, alta1, null],
  ['Caso 2 (alta encadenada)', 'caso2', CAMPOS_ALTA, alta2, alta2],
  ['Caso 3 (anulación encadenada)', 'caso3', CAMPOS_ANULACION, anulacion3, anulacion3],
];

let anterior = null;
for (const [titulo, clave, campos, registro, encadena] of casos) {
  if (encadena) encadena.Huella = anterior; // la huella del registro anterior, ya calculada
  const c = cadena(campos, registro);
  const h = huella(c);
  console.log(`${titulo}\n  cadena: ${c}\n  huella: ${h}`);
  comprobar('cadena', c, OFICIAL[clave].cadena);
  comprobar('huella', h, OFICIAL[clave].huella);
  if (!/^[0-9A-F]{64}$/.test(h)) { fallos++; console.log('  FALLO  la huella no tiene 64 caracteres hexadecimales en mayúsculas'); }
  anterior = h;
}

// Caso 4: el registro de ejemplo de la AEAT (aeat/ejemplos/ejemploRegistro.xml), que viene en
// AnexosEjemplosFirmaRegFact.zip, junto a las especificaciones de la firma v0.1.5:
// https://www.agenciatributaria.es/static_files/AEAT_Desarrolladores/EEDD/IVA/VERI-FACTU/Espec-Tecnicas/AnexosEjemplosFirmaRegFact.zip
// Es una R3 con huella anterior y los importes tal como van en el XML (41.4 y 241.4, sin ceros
// a la derecha). Su campo <Huella> es el valor esperado.
const alta4 = {
  IDEmisorFactura: '89890001K', NumSerieFactura: '12345678-G66', FechaExpedicionFactura: '03-02-2025',
  TipoFactura: 'R3', CuotaTotal: '41.4', ImporteTotal: '241.4',
  Huella: 'C9AF4AF1EF5EBBA700350DE3EEF12C2D355C56AC56F13DB2A25E0031BD2B7ED5',
  FechaHoraHusoGenRegistro: '2025-02-03T14:30:00+01:00',
};
{
  const c = cadena(CAMPOS_ALTA, alta4);
  const h = huella(c);
  console.log(`Caso 4 (ejemploRegistro.xml de la AEAT)\n  cadena: ${c}\n  huella: ${h}`);
  comprobar('huella', h, 'FF954378B64ED331A9B2366AD317D86E9DEC1716B12DD0ACCB172A6DC4C105AA');
}

console.log(fallos === 0 ? '\nLas cuatro huellas coinciden con las oficiales.' : `\n${fallos} comprobaciones fallidas.`);
process.exitCode = fallos === 0 ? 0 : 1;
