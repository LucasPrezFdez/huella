// Entra en la demo levantada con Docker Compose, emite una factura y descarga su PDF. Sin dependencias.
//
//   node scripts/probar-compose.mjs [http://localhost:8080]

const URL_BASE = process.argv[2] ?? 'http://localhost:8080';
const cookies = new Map();

async function pedir(metodo, ruta, { json, formulario } = {}) {
  const cabeceras = { cookie: [...cookies].map(([k, v]) => `${k}=${v}`).join('; ') };
  if (cookies.has('XSRF-TOKEN')) cabeceras['X-XSRF-TOKEN'] = cookies.get('XSRF-TOKEN');
  if (json) cabeceras['content-type'] = 'application/json';
  const respuesta = await fetch(URL_BASE + ruta, {
    method: metodo, headers: cabeceras, body: json ? JSON.stringify(json) : formulario && new URLSearchParams(formulario),
  });
  for (const cookie of respuesta.headers.getSetCookie()) {
    const [, nombre, valor] = cookie.match(/^([^=]+)=([^;]*)/);
    if (valor) cookies.set(nombre, valor);
    else cookies.delete(nombre);
  }
  return respuesta;
}

async function exigir(estado, metodo, ruta, cuerpo) {
  const respuesta = await pedir(metodo, ruta, cuerpo);
  if (respuesta.status !== estado) {
    throw new Error(`${metodo} ${ruta}: ${respuesta.status} en vez de ${estado}\n${(await respuesta.text()).slice(0, 500)}`);
  }
  console.log(`  ${estado}  ${metodo} ${ruta}`);
  return respuesta;
}

await exigir(401, 'GET', '/api/sesion');
await exigir(204, 'POST', '/api/sesion', { formulario: { correo: 'facturacion@ejemplo.test', clave: 'prueba-huella' } });
const sesion = await (await exigir(200, 'GET', '/api/sesion')).json();
const empresa = sesion.empresas.find((e) => e.rol === 'FACTURACION');
const ruta = `/api/empresas/${empresa.id}`;
const series = await (await exigir(200, 'GET', `${ruta}/series`)).json();
const borrador = await (await exigir(201, 'POST', `${ruta}/facturas`, {
  json: {
    tipo: 'F2', serieId: series.find((s) => s.tipo === 'SIMPLIFICADA').id, retencion: '0',
    lineas: [{ descripcion: 'Prueba del Compose', cantidad: '2', precio: '10', descuento: '0', tipoIva: '21' }],
  },
})).json();
const factura = await (await exigir(200, 'POST', `${ruta}/facturas/${borrador.id}/emitir`, { json: { version: borrador.version } })).json();
const pdf = Buffer.from(await (await exigir(200, 'GET', `${ruta}/facturas/${borrador.id}/pdf`)).arrayBuffer());
if (!pdf.subarray(0, 5).equals(Buffer.from('%PDF-'))) throw new Error('Lo descargado no es un PDF');
const cadena = await (await exigir(200, 'GET', `${ruta}/registros/verificacion`)).json();
if (!cadena.correcta) throw new Error('La cadena de registros no cuadra');
console.log(`Emitida ${factura.numero}, con ${cadena.registros} registros en la cadena.`);
