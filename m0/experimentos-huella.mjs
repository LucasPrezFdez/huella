// experimentos.mjs: qué cambia la huella VERI*FACTU y qué no.
// Parte de los casos 1 y 2 del documento de la huella v0.1.2 (27-08-2024) y cambia una sola cosa cada vez.
// Uso: node experimentos.mjs   (imprime una tabla en Markdown)
import { createHash } from 'node:crypto';

const OFICIAL1 = '3C464DAF61ACB827C65FDA19F352A4E3BDC2C640E9E9FC4CC058073F38F12F60';
const OFICIAL2 = 'F7B94CFD8924EDFF273501B01EE5153E4CE8F259766F88CF6ACB8935802A2B97';

const trimJava = (v) => v.replace(/^[\u0000-\u0020]+|[\u0000-\u0020]+$/g, ''); // String.trim() de Java
const trimJs = (v) => v.trim();                                                  // String.prototype.trim de JS
const sinTrim = (v) => v;

const sha = (s, enc = 'utf8') => createHash('sha256').update(Buffer.from(s, enc)).digest('hex').toUpperCase();

const CASO1 = [
  ['IDEmisorFactura', '89890001K'], ['NumSerieFactura', '12345678/G33'], ['FechaExpedicionFactura', '01-01-2024'],
  ['TipoFactura', 'F1'], ['CuotaTotal', '12.35'], ['ImporteTotal', '123.45'], ['Huella', ''],
  ['FechaHoraHusoGenRegistro', '2024-01-01T19:20:30+01:00'],
];
const CASO2 = [
  ['IDEmisorFactura', '89890001K'], ['NumSerieFactura', '12345679/G34'], ['FechaExpedicionFactura', '01-01-2024'],
  ['TipoFactura', 'F1'], ['CuotaTotal', '12.35'], ['ImporteTotal', '123.45'], ['Huella', OFICIAL1],
  ['FechaHoraHusoGenRegistro', '2024-01-01T19:20:35+01:00'],
];

function construir(pares, { trim = trimJava, sep = '&', igual = '=', cod = (v) => v } = {}) {
  return pares.map(([k, v]) => `${k}${igual}${cod(trim(v ?? ''))}`).join(sep);
}
const con = (pares, campo, valor) => pares.map(([k, v]) => [k, k === campo ? valor : v]);
const sin = (pares, campo) => pares.filter(([k]) => k !== campo);

const filas = [];
function fila(regla, variante, cadena, { ref = OFICIAL1, enc = 'utf8', huella } = {}) {
  const h = huella ?? sha(cadena, enc);
  filas.push({ regla, variante, cadena, h, igual: h === ref });
}

// Referencia
fila('Referencia', 'Caso 1 tal cual (oficial)', construir(CASO1));

// A. Espacios
fila('Espacios', 'NumSerieFactura "  12345678/G33  " recortado como en Java (trim)', construir(con(CASO1, 'NumSerieFactura', '  12345678/G33  ')));
fila('Espacios', 'NumSerieFactura "  12345678/G33  " sin recortar', construir(con(CASO1, 'NumSerieFactura', '  12345678/G33  '), { trim: sinTrim }));
fila('Espacios', 'Tabulador y salto de línea en los extremos, recortado como en Java', construir(con(CASO1, 'NumSerieFactura', '\t12345678/G33\r\n')));
fila('Espacios', 'Espacio interior "12345678 /G33" (trim no lo quita)', construir(con(CASO1, 'NumSerieFactura', '12345678 /G33')));
fila('Espacios', 'Espacio duro U+00A0 al final, recortado como en Java (no lo quita)', construir(con(CASO1, 'NumSerieFactura', '12345678/G33\u00A0')));
fila('Espacios', 'Espacio duro U+00A0 al final, recortado como en JS (sí lo quita)', construir(con(CASO1, 'NumSerieFactura', '12345678/G33\u00A0'), { trim: trimJs }));
fila('Espacios', 'BOM U+FEFF al principio, recortado como en Java (no lo quita)', construir(con(CASO1, 'IDEmisorFactura', '\uFEFF89890001K')));
fila('Espacios', 'BOM U+FEFF al principio, recortado como en JS (sí lo quita)', construir(con(CASO1, 'IDEmisorFactura', '\uFEFF89890001K'), { trim: trimJs }));

// B. Importes
fila('Importes', 'CuotaTotal "12.350" (un cero más a la derecha)', construir(con(CASO1, 'CuotaTotal', '12.350')));
fila('Importes', 'ImporteTotal "123.450"', construir(con(CASO1, 'ImporteTotal', '123.450')));
fila('Importes', 'CuotaTotal "12,35" (coma decimal, p. ej. String.format con Locale es_ES)', construir(con(CASO1, 'CuotaTotal', '12,35')));
fila('Importes', 'CuotaTotal "+12.35"', construir(con(CASO1, 'CuotaTotal', '+12.35')));
{
  // Registro hipotético (no oficial): el caso 1 con CuotaTotal 12.1, para comparar formas del mismo número.
  const base = construir(con(CASO1, 'CuotaTotal', '12.1'));
  const hBase = sha(base);
  for (const v of ['12.1', '12.10', '12.100']) {
    fila('Importes (hipotético)', `CuotaTotal "${v}" frente a "12.1"`, construir(con(CASO1, 'CuotaTotal', v)), { ref: hBase });
  }
  const base100 = construir(con(CASO1, 'ImporteTotal', '100'));
  const h100 = sha(base100);
  for (const v of ['100', '100.0', '100.00', '1E+2']) {
    fila('Importes (hipotético)', `ImporteTotal "${v}" frente a "100"`, construir(con(CASO1, 'ImporteTotal', v)), { ref: h100 });
  }
}

// C. Huella vacía en el primer registro
fila('Huella vacía', '"Huella=" con espacios "   ", recortado', construir(con(CASO1, 'Huella', '   ')));
fila('Huella vacía', 'Valor null tratado como "" (getValorCampo del documento)', construir(con(CASO1, 'Huella', null)));
fila('Huella vacía', 'Campo Huella omitido (sin "Huella=")', construir(sin(CASO1, 'Huella')));
fila('Huella vacía', '"Huella=null" (concatenar null sin comprobarlo)', construir(CASO1).replace('Huella=&', 'Huella=null&'));
fila('Huella vacía', '"Huella=" seguido de 64 ceros', construir(con(CASO1, 'Huella', '0'.repeat(64))));

// D. Fechas
fila('Fechas', 'FechaExpedicionFactura "2024-01-01" (ISO)', construir(con(CASO1, 'FechaExpedicionFactura', '2024-01-01')));
fila('Fechas', 'FechaExpedicionFactura "1-1-2024"', construir(con(CASO1, 'FechaExpedicionFactura', '1-1-2024')));
fila('Fechas', 'FechaExpedicionFactura "01/01/2024"', construir(con(CASO1, 'FechaExpedicionFactura', '01/01/2024')));
fila('Fechas', 'FechaHoraHusoGenRegistro "2024-01-01T18:20:30Z" (mismo instante en UTC)', construir(con(CASO1, 'FechaHoraHusoGenRegistro', '2024-01-01T18:20:30Z')));
fila('Fechas', 'FechaHoraHusoGenRegistro "2024-01-01T18:20:30+00:00" (mismo instante)', construir(con(CASO1, 'FechaHoraHusoGenRegistro', '2024-01-01T18:20:30+00:00')));
fila('Fechas', 'FechaHoraHusoGenRegistro "2024-01-01T19:20:30.000+01:00" (con milisegundos)', construir(con(CASO1, 'FechaHoraHusoGenRegistro', '2024-01-01T19:20:30.000+01:00')));
fila('Fechas', 'FechaHoraHusoGenRegistro "2024-01-01T19:20:30+0100" (huso sin dos puntos)', construir(con(CASO1, 'FechaHoraHusoGenRegistro', '2024-01-01T19:20:30+0100')));
fila('Fechas', 'FechaHoraHusoGenRegistro "2024-01-01 19:20:30+01:00" (espacio en vez de T)', construir(con(CASO1, 'FechaHoraHusoGenRegistro', '2024-01-01 19:20:30+01:00')));
fila('Fechas', 'FechaHoraHusoGenRegistro "2024-01-01T19:20:30" (sin huso)', construir(con(CASO1, 'FechaHoraHusoGenRegistro', '2024-01-01T19:20:30')));
{
  const iso = new Date('2024-01-01T19:20:30+01:00').toISOString(); // lo que da Date de JS
  fila('Fechas', `Date#toISOString() de JS: "${iso}"`, construir(con(CASO1, 'FechaHoraHusoGenRegistro', iso)));
  const base = construir(con(CASO1, 'FechaHoraHusoGenRegistro', '2024-01-01T19:20:00+01:00'));
  fila('Fechas (hipotético)', '"…T19:20+01:00" (sin segundos, como OffsetDateTime#toString con :00) frente a "…T19:20:00+01:00"',
    construir(con(CASO1, 'FechaHoraHusoGenRegistro', '2024-01-01T19:20+01:00')), { ref: sha(base) });
}

// E. Orden de los campos
{
  const p = [...CASO1]; [p[4], p[5]] = [p[5], p[4]];
  fila('Orden', 'CuotaTotal e ImporteTotal intercambiados', construir(p));
  fila('Orden', 'Campos en orden alfabético', construir([...CASO1].sort((a, b) => a[0].localeCompare(b[0]))));
  const q = [...CASO1]; const [h] = q.splice(6, 1); q.push(h);
  fila('Orden', 'Huella al final, después de FechaHoraHusoGenRegistro', construir(q));
}

// F. Separadores, nombres y copia del PDF
fila('Separadores', '"&" sobrante al final', construir(CASO1) + '&');
fila('Separadores', '";" en vez de "&"', construir(CASO1, { sep: ';' }));
fila('Separadores', 'Salto de línea en vez de "&"', construir(CASO1, { sep: '\n' }));
fila('Separadores', '" = " con espacios alrededor del igual', construir(CASO1, { igual: ' = ' }));
fila('Separadores', 'Valores codificados como URL (getValorCampoEncoded del documento)', construir(CASO1, { cod: encodeURIComponent }));
fila('Nombres', '"IdEmisorFactura" en vez de "IDEmisorFactura"', construir(CASO1).replace('IDEmisorFactura', 'IdEmisorFactura'));
fila('Nombres', '"FechaHoraUsoGenRegistro" (sin H, como la variable del ejemplo Java)', construir(CASO1).replace('Huso', 'Uso'));
fila('Valores', 'TipoFactura "f1" en minúsculas', construir(con(CASO1, 'TipoFactura', 'f1')));
fila('Valores', 'IDEmisorFactura "89890001k" en minúsculas', construir(con(CASO1, 'IDEmisorFactura', '89890001k')));
fila('Copia del PDF', 'Salto de línea tras «FechaExped» (copiado del PDF)', construir(CASO1).replace('FechaExpedicionFactura', 'FechaExped\nicionFactura'));
fila('Copia del PDF', 'Salto de línea tras «01-01-» (copiado del PDF)', construir(CASO1).replace('01-01-2024', '01-01-\n2024'));
fila('Copia del PDF', 'Comilla tipográfica \u201D pegada al final', construir(CASO1) + '\u201D');

// G. Salida y codificación
{
  const min = sha(construir(CASO1)).toLowerCase();
  fila('Salida', 'Hexadecimal en minúsculas (comparado como texto)', construir(CASO1), { huella: min });
  fila('Salida', 'Caso 2 encadenado con la huella anterior en minúsculas', construir(con(CASO2, 'Huella', min)), { ref: OFICIAL2 });
  const b64 = createHash('sha256').update(construir(CASO1), 'utf8').digest('base64');
  fila('Salida', 'Base64 en vez de hexadecimal', construir(CASO1), { huella: b64 });
  fila('Codificación', 'Caso 1 codificado en ISO-8859-1 (todo ASCII)', construir(CASO1), { enc: 'latin1' });
  fila('Codificación', 'Caso 1 codificado en UTF-16LE', construir(CASO1), { enc: 'utf16le' });
  const conN = construir(con(CASO1, 'NumSerieFactura', 'Nº1/AÑO'));
  const hUtf8 = sha(conN, 'utf8');
  fila('Codificación (hipotético)', 'NumSerieFactura "Nº1/AÑO" en ISO-8859-1 frente a UTF-8', conN, { enc: 'latin1', ref: hUtf8 });
  fila('Codificación (hipotético)', 'NumSerieFactura "Nº1/AÑO" en UTF-8 frente a UTF-8', conN, { enc: 'utf8', ref: hUtf8 });
}

// Tabla
const esc = (s) => s.replace(/[\u0000-\u001f\u007f-\u00a0\ufeff\u2000-\u200f]/g, (c) => c === "\n" ? "\\n" : c === "\t" ? "\\t" : c === "\r" ? "\\r" : "\\u" + c.charCodeAt(0).toString(16).toUpperCase().padStart(4, "0")).replace(/\|/g, "\\|");
console.log('| # | Regla | Variante | ¿Igual a la referencia? | Huella obtenida |');
console.log('|---|---|---|---|---|');
filas.forEach((f, i) => console.log(`| ${i + 1} | ${f.regla} | ${esc(f.variante)} | ${f.igual ? '**Sí**' : 'No'} | \`${f.h}\` |`));
console.log('\nCadenas usadas:\n');
filas.forEach((f, i) => console.log(`${i + 1}. \`${esc(f.cadena)}\``));
