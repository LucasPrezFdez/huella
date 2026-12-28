// Mide lo que tarda alguien en entrar en la demo: abrir la página, pulsar un usuario y ver sus facturas. No cambia nada.
//
//   node scripts/demo/medir.mjs https://… [segundos máximos]

const base = process.argv[2]?.replace(/\/$/, '');
const maximo = Number(process.argv[3] ?? 60);
if (!base) throw new Error('Falta la dirección de la demo');

const inicio = performance.now();
const cookies = new Map();
const segundos = () => ((performance.now() - inicio) / 1000).toFixed(1);

async function pedir(estado, ruta, opciones = {}) {
  const respuesta = await fetch(base + ruta, {
    ...opciones, signal: AbortSignal.timeout(180_000),
    headers: { cookie: [...cookies].map((c) => c.join('=')).join('; '), 'x-xsrf-token': cookies.get('XSRF-TOKEN') ?? '' },
  });
  for (const cookie of respuesta.headers.getSetCookie()) {
    const [, nombre, valor] = cookie.match(/^([^=]+)=([^;]*)/);
    cookies.set(nombre, valor);
  }
  const texto = await respuesta.text();
  if (respuesta.status !== estado) throw new Error(`${ruta}: ${respuesta.status} en vez de ${estado}\n${texto.slice(0, 300)}`);
  console.log(`${segundos().padStart(6)} s  ${ruta}`);
  return texto;
}

const pagina = await pedir(200, '/entrar');
await Promise.all([...pagina.matchAll(/(?:src|href)="([^":]+\.(?:js|css))"/g)].map(([, f]) => pedir(200, '/' + f.replace(/^\//, ''))));
await pedir(401, '/api/sesion');
await pedir(204, '/api/sesion', { method: 'POST', body: new URLSearchParams({ correo: 'consulta@ejemplo.test', clave: 'prueba-huella' }) });
const { empresas } = JSON.parse(await pedir(200, '/api/sesion'));
const { total } = JSON.parse(await pedir(200, `/api/empresas/${empresas[0].id}/facturas`));
if (!total) throw new Error('La demo no tiene facturas de ejemplo');
console.log(`Dentro en ${segundos()} s. El máximo es ${maximo} s.`);
if (performance.now() - inicio > maximo * 1000) process.exitCode = 1;
