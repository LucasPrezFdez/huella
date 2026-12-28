import { readFile } from 'node:fs/promises';
import { expect, test } from '@playwright/test';
import { DOS, entrar, revisar } from './comun';

test('entrar, emitir, descargar el PDF y ver su registro', async ({ page }) => {
  const errores: string[] = [];
  page.on('pageerror', (e) => errores.push(e.message));
  page.on('console', (m) => m.type() === 'error' && !m.text().includes('401') && errores.push(m.text()));

  await entrar(page, 'Facturación');
  await page.getByRole('link', { name: 'Nueva factura' }).click();
  await page.getByLabel('Cliente', { exact: true }).fill('dos');
  await expect(page.locator('#lista-clientes option')).toHaveCount(1);
  await page.getByLabel('Cliente', { exact: true }).fill((await page.locator('#lista-clientes option').getAttribute('value')) ?? '');
  await page.getByLabel('Retención de IRPF').selectOption('15');

  // El catálogo rellena el precio y el IVA.
  const primera = page.getByRole('listitem', { name: 'Línea 1' });
  await primera.getByLabel('Descripción').pressSequentially('Hora de consultoría');
  await expect(primera.getByLabel('Precio sin IVA')).toHaveValue('45');
  await primera.getByLabel('Cantidad').fill('2,5');
  await expect(primera).toContainText('112,50 €');

  await page.getByRole('button', { name: 'Añadir línea' }).click();
  const segunda = page.getByRole('listitem', { name: 'Línea 2' });
  await expect(segunda.getByLabel('Descripción')).toBeFocused();
  await segunda.getByLabel('Descripción').fill('Manual para el equipo');
  await segunda.getByLabel('Precio sin IVA').fill('10');
  await segunda.getByLabel('IVA', { exact: true }).selectOption({ label: '4 %' });
  // 122,50 + 23,63 + 0,40 − 18,38
  await expect(page.getByRole('region', { name: 'Totales' })).toContainText('128,15 €');
  await revisar(page);

  await page.getByRole('button', { name: 'Guardar y revisar' }).click();
  await page.getByRole('button', { name: 'Emitir', exact: true }).click();
  await expect(page.getByRole('dialog')).toContainText(DOS);
  await revisar(page);
  await page.getByRole('button', { name: 'Emitir factura' }).click();

  const titulo = page.getByRole('heading', { level: 1 });
  await expect(titulo).toContainText(/F-\d{4}-\d{6}/);
  const numero = (await titulo.innerText()).match(/F-\d{4}-\d{6}/)![0];
  const bajada = page.waitForEvent('download');
  await page.getByRole('link', { name: 'Descargar PDF' }).click();
  const pdf = await bajada;
  expect(pdf.suggestedFilename()).toBe(`${numero}.pdf`);
  expect((await readFile(await pdf.path())).subarray(0, 5).toString()).toBe('%PDF-');

  await expect(page.locator('.registro .codigo')).toHaveText(/^[0-9A-F]{64}$/);
  const huella = await page.locator('.registro .codigo').innerText();
  await revisar(page);

  await page.getByRole('link', { name: 'Registros', exact: true }).click();
  await expect(page.locator('.cadena > li').first()).toContainText(numero);
  await expect(page.locator('.cadena > li').first()).toContainText(huella);
  await page.getByRole('button', { name: 'Comprobar la cadena' }).click();
  await expect(page.getByText('La cadena está entera.')).toBeVisible();
  expect(errores).toEqual([]);
});

test('rectificar una factura y anular otra', async ({ page }) => {
  await entrar(page, 'Facturación');
  const emitir = async (importe: string) => {
    await page.getByRole('link', { name: 'Facturas', exact: true }).click();
    await page.getByRole('link', { name: 'Nueva factura' }).click();
    await page.getByText('Simplificada, sin cliente').click();
    await page.getByLabel('Descripción').fill('Venta de mostrador');
    await page.getByLabel('Precio sin IVA').fill(importe);
    await page.getByRole('button', { name: 'Guardar y revisar' }).click();
    await page.getByRole('button', { name: 'Emitir', exact: true }).click();
    await page.getByRole('button', { name: 'Emitir factura' }).click();
    await expect(page.getByRole('heading', { level: 1 })).toContainText(/S-\d{4}-\d{6}/);
  };

  await emitir('20');
  await page.getByRole('button', { name: 'Rectificar' }).click();
  await page.getByRole('button', { name: 'Crear rectificativa' }).click();
  await expect(page.getByLabel('Motivo')).toBeFocused();
  await expect(page.getByRole('dialog').getByText('Escribe el motivo')).toBeVisible();
  await page.getByLabel('Motivo').fill('Devolución de la mitad');
  await page.getByRole('button', { name: 'Crear rectificativa' }).click();
  await expect(page.getByLabel('Cantidad')).toHaveValue('-1');
  await expect(page.getByLabel('IVA', { exact: true })).toHaveValue('21');
  await page.getByLabel('Cantidad').fill('-0,5');
  await page.getByRole('button', { name: 'Guardar y revisar' }).click();
  await expect(page.getByRole('article', { name: 'La factura' }).getByText('−12,10 €')).toBeVisible();
  await page.getByRole('button', { name: 'Emitir', exact: true }).click();
  await page.getByRole('button', { name: 'Emitir factura' }).click();
  await expect(page.getByRole('heading', { level: 1 })).toContainText(/RS-\d{4}-\d{6}/);

  await emitir('5');
  await page.getByRole('button', { name: 'Anular' }).click();
  await page.getByRole('button', { name: 'Anular factura' }).click();
  await expect(page.getByRole('heading', { level: 1 })).toContainText('Anulada');
  await expect(page.locator('.registro')).toHaveCount(2);
  await expect(page.getByRole('button', { name: 'Rectificar' })).toHaveCount(0);
});

test('los errores salen junto a su campo y los cambios no se pierden', async ({ page }) => {
  await entrar(page, 'Facturación');
  await page.getByRole('link', { name: 'Clientes', exact: true }).click();
  await page.getByRole('button', { name: 'Nuevo cliente' }).click();
  await page.getByLabel('NIF', { exact: true }).fill('0'.repeat(8) + 'T');
  await page.getByLabel('Nombre o razón social').fill('Alguien');
  await page.getByLabel('Domicilio').fill('Calle Mayor, 1');
  await page.getByLabel('Código postal').fill('28013');
  await page.getByLabel('Municipio').fill('Madrid');
  await page.getByRole('button', { name: 'Guardar cliente' }).click();
  await expect(page.getByLabel('NIF', { exact: true })).toBeFocused();
  await expect(page.getByText('En la demo solo se admiten los NIF de ejemplo')).toBeVisible();
  await revisar(page);
  await page.keyboard.press('Escape');

  await page.getByRole('link', { name: 'Facturas', exact: true }).click();
  await page.getByRole('link', { name: 'Nueva factura' }).click();
  await page.getByLabel('Precio sin IVA').fill('doce');
  await page.getByRole('button', { name: 'Guardar y revisar' }).click();
  await expect(page.getByText('No es un número')).toBeVisible();
  page.once('dialog', (d) => d.dismiss());
  await page.getByRole('link', { name: 'Volver sin guardar' }).click();
  await expect(page.getByLabel('Precio sin IVA')).toHaveValue('doce');
});

test('quien consulta no ve cómo cambiar nada, y al salir hay que volver a entrar', async ({ page }) => {
  await entrar(page, 'Consulta');
  await expect(page.getByRole('link', { name: 'Nueva factura' })).toHaveCount(0);
  await page.getByRole('link', { name: 'Ajustes', exact: true }).click();
  await expect(page.getByLabel('Razón social')).toBeDisabled();
  await expect(page.getByRole('heading', { name: 'Quién tiene acceso' })).toHaveCount(0);
  const dentro = page.url();
  await page.getByRole('button', { name: 'Salir' }).click();
  await expect(page).toHaveURL(/\/entrar$/);
  await page.goto(dentro);
  await expect(page).toHaveURL(/\/entrar\?volver=/);
  await page.getByRole('button', { name: /^Consulta/ }).click();
  await expect(page).toHaveURL(dentro);
});

test('si la sesión caduca a medias, lo escrito sigue ahí al volver a entrar', async ({ page, context }) => {
  await entrar(page, 'Facturación');
  await page.getByRole('link', { name: 'Nueva factura' }).click();
  await page.getByText('Simplificada, sin cliente').click();
  await page.getByLabel('Descripción').fill('Algo largo de escribir');
  await page.getByLabel('Precio sin IVA').fill('33');
  await expect(page.getByRole('region', { name: 'Totales' })).toContainText('39,93 €'); // que no quede ninguna cuenta en marcha
  await context.clearCookies({ name: 'JSESSIONID' });
  await page.getByLabel('Cantidad').fill('2');
  await expect(page).toHaveURL(/\/entrar\?volver=/);
  await page.getByRole('button', { name: /^Facturación/ }).click();
  await expect(page.getByText('Hemos recuperado lo que tenías sin guardar')).toBeVisible();
  await expect(page.getByLabel('Descripción')).toHaveValue('Algo largo de escribir');
  await expect(page.getByLabel('Precio sin IVA')).toHaveValue('33');
  await expect(page.getByLabel('Cantidad')).toHaveValue('2');
  await expect(page.getByLabel('Simplificada, sin cliente')).toBeChecked();
});

test('el motivo de un rechazo se ve dentro de la ventana', async ({ page }) => {
  await entrar(page, 'Facturación');
  await page.getByRole('link', { name: 'Facturas', exact: true }).click();
  await page.getByRole('link', { name: 'Sin número' }).first().click();
  await page.route('**/emitir', (ruta) => ruta.fulfill({ status: 409, json: { detail: 'Alguien ha cambiado este borrador.' } }));
  await page.getByRole('button', { name: 'Emitir', exact: true }).click();
  await page.getByRole('button', { name: 'Emitir factura' }).click();
  await expect(page.getByRole('dialog').getByRole('alert')).toHaveText('Alguien ha cambiado este borrador.');
  await page.keyboard.press('Escape');
  await page.getByRole('button', { name: 'Emitir', exact: true }).click();
  await expect(page.getByRole('dialog').getByRole('alert')).toHaveCount(0);
});

test('la API se puede probar desde su documentación', async ({ page }) => {
  await entrar(page, 'Facturación');
  await page.goto('/api-docs');
  const respuesta = await page.request.get('/swagger-ui/swagger-initializer.js');
  expect(await respuesta.text()).toContain('X-XSRF-TOKEN');
  await expect(page.getByText('API de huella').first()).toBeVisible();
});
