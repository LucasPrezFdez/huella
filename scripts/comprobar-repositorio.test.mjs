import assert from 'node:assert/strict';
import { test } from 'node:test';
import {
  anclas, citaUrlDeEnvio, enlacesRotos, esCertificado, esCorreoNoreply, esTituloValido, leerPermitidos, lineasConNif,
} from './comprobar-repositorio.mjs';

const permitidos = leerPermitidos('# comentario\n89890001K  de ejemplo\n');

// Se construyen al ejecutar: este fichero también pasa por la comprobación.
const cifras = (n) => '1'.repeat(n);
const DNI = `${cifras(8)}A`;

test('detecta un NIF que no está en la lista, en cualquiera de sus formas', () => {
  const casos = {
    dni: DNI,
    minusculas: DNI.toLowerCase(),
    guion: `${cifras(8)}-A`,
    puntos: `${cifras(2)}.${cifras(3)}.${cifras(3)}-A`,
    prefijo: `ES${DNI}`,
    nie: `X${cifras(7)}A`,
    'nie con guiones': `X-${cifras(7)}-A`,
    sociedad: `B${cifras(8)}`,
    'sociedad con guion': `B-${cifras(8)}`,
  };
  for (const [nombre, nif] of Object.entries(casos)) {
    assert.deepEqual(lineasConNif(`primera línea\nNIF: ${nif}.`, permitidos), [2], nombre);
  }
});

test('admite los de la lista, también sin normalizar', () => {
  for (const nif of ['89890001K', '89890001k', 'ES89890001K', '89.890.001-K']) {
    assert.deepEqual(lineasConNif(nif, permitidos), [], nif);
  }
});

test('un NIF permitido no tapa a otro en la misma línea', () => {
  assert.deepEqual(lineasConNif(`89890001K y ${DNI}`, permitidos), [1]);
});

test('no confunde fechas, huellas ni números de factura', () => {
  for (const texto of ['14-12-2026', '2024-01-01T19:20:30+01:00', 'F-2026-000001', '12345678/G33', `a${DNI}f0`]) {
    assert.deepEqual(lineasConNif(texto, permitidos), [], texto);
  }
});

test('certificados y URL de envío', () => {
  assert.ok(esCertificado('certs/huella.P12'));
  assert.ok(!esCertificado('docs/p12.md'));
  const url = ['https://ejemplo', 'wlpl', 'TIKE-CONT', 'ws', 'x'].join('/');
  assert.ok(citaUrlDeEnvio('src/application.yml', url));
  assert.ok(!citaUrlDeEnvio('docs/fuentes.md', url));
  assert.ok(!citaUrlDeEnvio('src/Qr.java', 'https://ejemplo/wlpl/TIKE-CONT/ValidarQR'));
});

test('título del PR', () => {
  for (const t of ['feat(facturacion): numerar al emitir', 'docs: aceptar el ADR-003', 'feat!: cambiar la API']) assert.ok(esTituloValido(t), t);
  for (const t of ['Numeración', 'feat:', 'feature: x', 'Merge branch x']) assert.ok(!esTituloValido(t), t);
});

test('correo de los commits', () => {
  assert.ok(esCorreoNoreply('1+alguien@users.noreply.github.com'));
  assert.ok(esCorreoNoreply('noreply@github.com'));
  assert.ok(!esCorreoNoreply('alguien@example.com'));
});

test('enlaces internos', () => {
  const md = '# Uno\n[a](b.md#dos-más) [b](#uno) [c](no.md) [d](b.md#no) [e](https://x.es) `[f](nada.md)`';
  const leer = (ruta) => (ruta === 'docs/b.md' ? '## Dos (más)\n' : null);
  assert.deepEqual(enlacesRotos('docs/a.md', md, leer), ['no.md', 'b.md#no']);
  assert.deepEqual([...anclas('# A\n# A\n')], ['a', 'a-1']);
});
