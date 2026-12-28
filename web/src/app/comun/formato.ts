// Todo trabaja con texto: un importe no pasa nunca por `number`, que no puede guardar 0,1 con exactitud.

/** `-1234.5` → `-1.234,5` */
export function numero(valor: string): string {
  const [, signo, entero, decimales] = /^(-?)(\d+)(?:\.(\d+))?$/.exec(valor) ?? [];
  if (entero === undefined) return valor;
  const conPuntos = entero.replace(/\B(?=(\d{3})+(?!\d))/g, '.');
  return (signo ? '−' : '') + conPuntos + (decimales ? ',' + decimales : '');
}

export const euros = (valor: string): string => `${numero(valor)} €`;

/** Un precio puede llevar hasta seis decimales, y se enseña al menos con dos: `45` → `45,00 €` */
export function precio(valor: string): string {
  const [entero, decimales = ''] = valor.split('.');
  return euros(`${entero}.${decimales.padEnd(2, '0')}`);
}

/** Lo que se resta: `81.00` → `−81,00 €` */
export const menos = (valor: string): string => euros(valor.startsWith('-') ? valor.slice(1) : /[1-9]/.test(valor) ? `-${valor}` : valor);

/** `21.00` → `21 %` */
export const porcentaje = (valor: string): string => `${numero(sinCeros(valor))} %`;

/** `2026-12-28` → `28/12/2026` */
export const fecha = (iso: string | null): string => (iso ? iso.slice(0, 10).split('-').reverse().join('/') : '');

/** El día de hoy en este equipo, como lo escribe la API. */
export function hoy(dia = new Date()): string {
  const dos = (n: number) => String(n).padStart(2, '0');
  return `${dia.getFullYear()}-${dos(dia.getMonth() + 1)}-${dos(dia.getDate())}`;
}

const MESES = ['enero', 'febrero', 'marzo', 'abril', 'mayo', 'junio', 'julio', 'agosto', 'septiembre', 'octubre', 'noviembre', 'diciembre'];

/** `2026-12` → `diciembre` */
export const mesLargo = (mes: string): string => MESES[Number(mes.slice(5, 7)) - 1] ?? mes;

/** `2026-12` → `dic` */
export const mesCorto = (mes: string): string => mesLargo(mes).slice(0, 3);

/** `2026-12-28T12:00:00+01:00` → `28/12/2026, 12:00:00`, con la hora tal como está escrita. */
export const momento = (iso: string): string => `${fecha(iso)}, ${iso.slice(11, 19)}`;

const enEspana = new Intl.DateTimeFormat('es-ES', { dateStyle: 'short', timeStyle: 'medium', timeZone: 'Europe/Madrid' });

/** Un instante en UTC → la hora peninsular. */
export const instante = (iso: string): string => enEspana.format(new Date(iso));

/** `21.00` → `21`, para comparar tipos de IVA que vienen de sitios distintos. */
export const sinCeros = (valor: string): string => (valor.includes('.') ? valor.replace(/\.?0+$/, '') : valor);

/**
 * Lo que escribe una persona → el decimal que entiende la API, o `null` si no es un número.
 * La coma separa los decimales. Un punto seguido de grupos de tres cifras separa miles: `1.500` son mil quinientos,
 * pero `0.500` es medio.
 */
export function aDecimal(texto: string): string | null {
  let limpio = texto.trim().replace(/\s/g, '').replace('−', '-');
  if (limpio.includes(',') || /^-?[1-9]\d{0,2}(\.\d{3})+$/.test(limpio)) {
    if (!/^-?(\d{1,3}(\.\d{3})+|\d+)?(,\d*)?$/.test(limpio)) return null;
    limpio = limpio.replaceAll('.', '').replace(',', '.');
  }
  const [, signo, entero, decimales] = /^(-?)(\d*)\.?(\d*)$/.exec(limpio) ?? [];
  if (entero === undefined || (!entero && !decimales)) return null;
  return signo + (entero || '0') + (decimales ? '.' + decimales : '');
}

/** El decimal de la API → cómo se enseña en un campo que se puede editar. */
export const aTexto = (decimal: string): string => decimal.replace('.', ',');

export interface Trimestre { anio: number; trimestre: number }

export const trimestreDe = (dia: Date): Trimestre => ({ anio: dia.getFullYear(), trimestre: Math.floor(dia.getMonth() / 3) + 1 });

export function fechasDe({ anio, trimestre }: Trimestre): { desde: string; hasta: string } {
  const ultimoDia = [31, 30, 30, 31][trimestre - 1];
  const mes = (n: number) => String(n).padStart(2, '0');
  return { desde: `${anio}-${mes(trimestre * 3 - 2)}-01`, hasta: `${anio}-${mes(trimestre * 3)}-${ultimoDia}` };
}

/**
 * Los arcos de la huella dactilar de un registro: cinco crestas con los cortes que salen de su SHA-256. Dos registros
 * distintos dan dibujos distintos. Es un adorno que ayuda a reconocerlos: lo que se comprueba es la huella escrita.
 */
export function crestas(sha256: string): { radio: number; trazo: string; giro: number }[] {
  const cifra = (i: number) => parseInt(sha256[i % sha256.length] ?? '0', 16) || 0;
  return [0, 1, 2, 3, 4].map((anillo) => {
    const cortes = 2 + anillo;
    const trazos = Array.from({ length: cortes }, (_, k) => [6 + cifra(anillo * 11 + k * 2), 3 + cifra(anillo * 11 + k * 2 + 1) / 3]);
    const largo = trazos.flat().reduce((a, b) => a + b, 0);
    return {
      radio: 4 + anillo * 4,
      trazo: trazos.flat().map((t) => ((t / largo) * 100).toFixed(2)).join(' '),
      giro: Math.round((cifra(55 + anillo) / 16) * 360),
    };
  });
}
