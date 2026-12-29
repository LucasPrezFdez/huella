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

const diaDe = (iso: string) => Date.UTC(Number(iso.slice(0, 4)), Number(iso.slice(5, 7)) - 1, Number(iso.slice(8, 10)));

/** `2026-12-28` y 30 → `2027-01-27` */
export const sumarDias = (iso: string, dias: number): string => new Date(diaDe(iso) + dias * 86_400_000).toISOString().slice(0, 10);

/** Cuánto falta para un vencimiento, o cuánto hace que pasó. */
export function plazo(vence: string | null, desde = hoy()): string {
  if (!vence) return 'Sin vencimiento';
  const dias = Math.round((diaDe(vence) - diaDe(desde)) / 86_400_000);
  if (dias === 0) return 'Vence hoy';
  const cuantos = Math.abs(dias) === 1 ? '1 día' : `${Math.abs(dias)} días`;
  return dias > 0 ? `Vence en ${cuantos}` : `${cuantos} de retraso`;
}

const MESES = ['enero', 'febrero', 'marzo', 'abril', 'mayo', 'junio', 'julio', 'agosto', 'septiembre', 'octubre', 'noviembre', 'diciembre'];

/** `2026-12` → `diciembre` */
export const mesLargo = (mes: string): string => MESES[Number(mes.slice(5, 7)) - 1] ?? mes;

/** `2026-12` → `dic` */
export const mesCorto = (mes: string): string => mesLargo(mes).slice(0, 3);

/** `2026-12-28T12:00:00+01:00` → `28/12/2026, 12:00:00`, con la hora tal como está escrita. */
export const momento = (iso: string): string => `${fecha(iso)}, ${iso.slice(11, 19)}`;

const enEspana = new Intl.DateTimeFormat('es-ES', { day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit', second: '2-digit', timeZone: 'Europe/Madrid' });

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

/** El contorno de la yema, dentro de un lienzo de 100 × 124. */
const enLaYema = (x: number, y: number) => Math.abs((x - 50) / 47) ** 2.3 + Math.abs((y - 62) / 60) ** 2.3 < 1;

/** Una curva que pasa por el medio de cada par de puntos. */
function suave(puntos: [number, number][]): string {
  const en = (x: number, y: number) => `${x.toFixed(1)} ${y.toFixed(1)}`;
  const curvas = puntos.slice(1, -1).map(([x, y], i) => `Q${en(x, y)} ${en((x + puntos[i + 2][0]) / 2, (y + puntos[i + 2][1]) / 2)}`);
  return `M${en(...puntos[0])}${curvas.join('')}`;
}

/**
 * Las crestas de la huella dactilar de un registro, como trazos de SVG. De su SHA-256 salen el núcleo, la inclinación, la
 * ondulación y los cortes: dos registros distintos dan dibujos distintos. Es un adorno que ayuda a reconocerlos: lo que se
 * comprueba es la huella escrita.
 */
export function crestas(sha256: string): string[] {
  const cifra = (i: number) => (parseInt(sha256[i % sha256.length] ?? '0', 16) || 0) / 15;
  const [nx, ny, giro] = [44 + cifra(0) * 12, 46 + cifra(1) * 10, (cifra(2) - 0.5) * 1.3];
  const [fase2, fase3, onda2, onda3] = [cifra(3) * 6.28, cifra(4) * 6.28, 0.04 + cifra(5) * 0.08, 0.02 + cifra(6) * 0.05];
  const trazos: string[] = [];
  for (let anillo = 0; anillo < 17; anillo++) {
    const radio = 2.6 + anillo * 5;
    const puntos = 20 + anillo * 4;
    const inclinacion = giro * Math.exp(-anillo / 7);
    // Hacia fuera, las crestas bajan y se abren: por arriba son arcos y por abajo se salen de la yema.
    const [cx, cy] = [nx + (50 - nx) * Math.min(1, anillo / 10), ny + anillo * 1.15];
    const cortes = Array.from({ length: anillo < 2 ? 1 : 2 }, (_, k) => cifra(7 + anillo * 3 + k) + cifra(8 + anillo * 3 + k) / 16 + k * 0.45);
    const ancho = 3.4 / (radio * 6.28);
    let tramo: [number, number][] = [];
    const cerrar = () => {
      if (tramo.length > 2) trazos.push(suave(tramo));
      tramo = [];
    };
    for (let p = 0; p <= puntos; p++) {
      const vuelta = (p / puntos + cortes[0]) % 1; // empieza en un corte, para que no se vea la costura
      const a = vuelta * 2 * Math.PI;
      const r = radio * (1 + onda2 * Math.sin(2 * a + fase2 + anillo * 0.12) + onda3 * Math.sin(3 * a + fase3 - anillo * 0.1));
      const [u, v] = [r * Math.cos(a), r * 1.28 * Math.sin(a)];
      const x = cx + u * Math.cos(inclinacion) - v * Math.sin(inclinacion);
      const y = cy + u * Math.sin(inclinacion) + v * Math.cos(inclinacion);
      const cortado = cortes.some((c) => Math.abs(((vuelta - c + 1.5) % 1) - 0.5) < Math.max(ancho, 0.6 / puntos));
      if (cortado || !enLaYema(x, y)) cerrar();
      else tramo.push([x, y]);
    }
    cerrar();
  }
  return trazos;
}
