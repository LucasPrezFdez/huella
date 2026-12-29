import { readFile } from 'node:fs/promises';
import { Locator, Page, expect, test } from '@playwright/test';
import { DOS, elegirCliente, entrar, revisar } from './comun';

test('entrar, emitir, descargar el PDF y ver su registro', async ({ page }) => {
  const errores: string[] = [];
  page.on('pageerror', (e) => errores.push(e.message));
  page.on('console', (m) => m.type() === 'error' && !m.text().includes('401') && errores.push(m.text()));

  await entrar(page, 'Facturación');
  await page.getByRole('link', { name: 'Nueva factura' }).click();
  await elegirCliente(page, 'dos', DOS);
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

  await page.getByRole('button', { name: 'Vista previa' }).click();
  await expect(page.getByRole('dialog')).toContainText('128,15 €');
  await revisar(page);
  await page.getByRole('button', { name: 'Seguir escribiendo' }).click();

  await page.getByRole('button', { name: 'Emitir factura' }).click();
  await expect(page.getByRole('dialog')).toContainText(DOS);
  await revisar(page);
  await page.getByRole('button', { name: 'Confirmar y emitir' }).click();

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
    await page.getByRole('button', { name: 'Emitir factura' }).click();
    await page.getByRole('button', { name: 'Confirmar y emitir' }).click();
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
  await page.getByRole('button', { name: 'Guardar borrador' }).click();
  await expect(page.getByRole('article', { name: 'La factura' }).getByText('−12,10 €')).toBeVisible();
  await page.getByRole('button', { name: 'Emitir factura' }).click();
  await page.getByRole('button', { name: 'Confirmar y emitir' }).click();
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
  await page.getByRole('button', { name: 'Guardar borrador' }).click();
  await expect(page.getByText('No es un número')).toBeVisible();
  await expect(page.getByText('Escribe la descripción')).toBeVisible();
  // Salir no pierde nada: lo escrito espera en este navegador.
  await page.getByRole('link', { name: '‹ Facturas' }).click();
  await page.getByRole('link', { name: 'Nueva factura' }).click();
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
  await page.getByLabel('Estado').selectOption('Borradores');
  await page.getByRole('link', { name: 'Sin número' }).first().click();
  await page.route('**/emitir', (ruta) => ruta.fulfill({ status: 409, json: { detail: 'Alguien ha cambiado este borrador.' } }));
  await page.getByRole('button', { name: 'Emitir factura' }).click();
  await page.getByRole('button', { name: 'Confirmar y emitir' }).click();
  await expect(page.getByRole('dialog').getByRole('alert')).toHaveText('Alguien ha cambiado este borrador.');
  await page.keyboard.press('Escape');
  await page.getByRole('button', { name: 'Emitir factura' }).click();
  await expect(page.getByRole('dialog').getByRole('alert')).toHaveCount(0);
});

test('la API se puede probar desde su documentación', async ({ page }) => {
  await entrar(page, 'Facturación');
  await page.goto('/api-docs');
  const respuesta = await page.request.get('/swagger-ui/swagger-initializer.js');
  expect(await respuesta.text()).toContain('X-XSRF-TOKEN');
  await expect(page.getByText('API de huella').first()).toBeVisible();
});

test('duplicar una factura, crear el cliente que falta y recuperar lo escrito al recargar', async ({ page }) => {
  await entrar(page, 'Facturación');
  await page.getByRole('link', { name: 'Facturas', exact: true }).click();
  await page.getByRole('link', { name: 'F-', exact: false }).last().click();
  await page.getByRole('link', { name: 'Duplicar' }).click();
  await expect(page.getByLabel('Cliente', { exact: true })).toHaveValue(DOS);
  await expect(page.getByRole('listitem', { name: 'Línea 1' }).getByLabel('Descripción')).not.toHaveValue('');
  await page.getByLabel('Cantidad').first().fill('7');
  await expect(page.getByText('Guardado en este navegador')).toBeVisible();

  await page.goto(page.url().split('?')[0]);
  await expect(page.getByText('Hemos recuperado lo que tenías sin guardar')).toBeVisible();
  await expect(page.getByLabel('Cantidad').first()).toHaveValue('7');

  // Con el teclado: escribir, bajar hasta «Crear» y aceptar.
  const cliente = page.getByLabel('Cliente', { exact: true });
  await cliente.fill('Panadería');
  await expect(page.getByRole('listbox', { name: 'Clientes' }).getByRole('option')).toHaveCount(1);
  await cliente.press('Enter');
  await expect(page.getByRole('dialog').getByLabel('Nombre o razón social')).toHaveValue('Panadería');
  await page.keyboard.press('Escape');

  await page.getByRole('button', { name: 'Emitir factura' }).click();
  await expect(page.getByText('Elige un cliente de la lista, o crea uno nuevo')).toBeVisible();
  await page.getByRole('button', { name: 'Descartarlo' }).click();
  await expect(cliente).toHaveValue('');
});

test('filtrar el listado y descargar varios PDF a la vez', async ({ page }) => {
  await entrar(page, 'Consulta');
  await page.getByRole('link', { name: 'Facturas', exact: true }).click();
  await elegirCliente(page, 'dos', DOS);
  await page.getByLabel('Fecha').selectOption('Este mes');
  await page.getByLabel('Ordenar').selectOption('Mayor importe');
  await expect(page).toHaveURL(/clienteId=.*desde=.*orden=IMPORTE/);
  await expect(page.locator('tfoot')).toContainText(/\d+ facturas/);
  await page.getByLabel(/^Elegir F-/).first().check();
  await page.getByLabel(/^Elegir F-/).nth(1).check();
  await revisar(page);
  const bajadas: string[] = [];
  page.on('download', (d) => bajadas.push(d.suggestedFilename()));
  await page.getByRole('button', { name: 'Descargar sus PDF' }).click();
  await expect(page.getByText('2 PDF descargados')).toBeVisible();
  await expect.poll(() => bajadas.length).toBe(2);
  await page.getByRole('button', { name: 'Quitar filtros' }).click();
  await expect(page).toHaveURL(/facturas\?orden=IMPORTE$/);
});

test('sin conexión se siguen viendo los últimos datos', async ({ page }) => {
  await entrar(page, 'Facturación');
  await page.getByRole('link', { name: 'Facturas', exact: true }).click();
  await expect(page.getByRole('region', { name: 'Lista de facturas' }).locator('tbody tr').first()).toBeVisible();
  await expect(page.locator('tfoot')).toBeVisible();
  await page.route('**/api/**', (ruta) => ruta.abort());
  await page.getByLabel('Estado').selectOption('Emitidas');
  await expect(page.getByText('No hay conexión con el servidor')).toBeVisible();
  await expect(page.locator('tbody tr').first()).toBeVisible();
  await page.unroute('**/api/**');
  await page.getByRole('button', { name: 'Volver a intentarlo' }).click();
  await expect(page.getByText('No hay conexión con el servidor')).toHaveCount(0);
});

/** La sesión ya no vale en el servidor, pero el navegador conserva sus cookies: así caduca de verdad. */
async function caducar(page: Page): Promise<void> {
  await page.waitForLoadState('networkidle');
  await page.waitForTimeout(600); // que no quede ninguna cuenta en marcha
  const sesion = (await page.context().cookies()).find((c) => c.name === 'JSESSIONID')!;
  await page.context().addCookies([{ ...sesion, value: 'CADUCADA' }]);
}

async function escribirFactura(page: Page): Promise<void> {
  await entrar(page, 'Facturación');
  await page.getByRole('link', { name: 'Nueva factura' }).click();
  await expect(page.getByRole('heading', { name: 'Nueva factura', level: 1 })).toBeVisible();
  await elegirCliente(page, 'dos', DOS);
  await page.getByLabel('Descripción').fill('Escrito antes de caducar');
  await page.getByLabel('Precio sin IVA').fill('77');
  await expect(page.getByText('Guardado en este navegador')).toBeVisible();
}

test('si la sesión caduca al confirmar la emisión, se vuelve a entrar y se emite', async ({ page }) => {
  await escribirFactura(page);
  await page.getByRole('button', { name: 'Emitir factura' }).click();
  await expect(page.getByRole('button', { name: 'Confirmar y emitir' })).toBeVisible();
  await caducar(page);
  await page.getByRole('button', { name: 'Confirmar y emitir' }).click();
  await expect(page).toHaveURL(/\/entrar\?volver=/);
  await page.getByRole('button', { name: /^Facturación/ }).click();
  await expect(page.getByLabel('Precio sin IVA')).toHaveValue('77');
  await page.getByRole('button', { name: 'Emitir factura' }).click();
  await page.getByRole('button', { name: 'Confirmar y emitir' }).click();
  await expect(page.getByRole('heading', { level: 1 })).toHaveText(/F-\d{4}-/);
});

test('si tras caducar entra otra persona, no ve lo que estaba escrito', async ({ page }) => {
  await escribirFactura(page);
  await caducar(page);
  await page.getByRole('button', { name: 'Guardar borrador' }).click();
  await expect(page).toHaveURL(/\/entrar\?volver=/);
  await page.getByRole('button', { name: /^Administración/ }).click();
  await expect(page.getByLabel('Descripción')).toHaveValue('');
  await expect(page.getByText('Hemos recuperado')).toHaveCount(0);
});

test('emitir una factura solo con el teclado', async ({ page, browserName }) => {
  await entrar(page, 'Facturación');
  const tabular = async (hasta: Locator) => {
    for (let i = 0; i < 20; i++) {
      await page.keyboard.press('Tab');
      if (await hasta.evaluate((e) => e === document.activeElement)) return;
    }
    throw new Error('No se llega con el tabulador');
  };
  // Safari, de fábrica, no para en los enlaces con el tabulador: allí se empieza ya en él.
  const nueva = page.getByRole('link', { name: 'Nueva factura' });
  await (browserName === 'webkit' ? nueva.focus() : tabular(nueva));
  await page.keyboard.press('Enter');
  await expect(page.getByRole('main', { name: 'Nueva factura' })).toBeFocused();

  // Sin rellenar nada, el foco va al primer campo que falla y el error es su descripción.
  await tabular(page.getByRole('button', { name: 'Emitir factura' }));
  await page.keyboard.press('Enter');
  const cliente = page.getByLabel('Cliente', { exact: true });
  await expect(cliente).toBeFocused();
  await expect(cliente).toHaveAccessibleDescription('Elige el cliente, o crea uno nuevo');

  await page.keyboard.type('dos');
  await expect(page.getByRole('option', { name: new RegExp(`^${DOS}\\s*, NIF\\s+89890002E$`) })).toHaveAttribute('aria-selected', 'true');
  await page.keyboard.press('Enter');
  await expect(cliente).toHaveValue(DOS);
  await tabular(page.getByLabel('Descripción'));
  await page.keyboard.type('Hecha sin ratón');
  await tabular(page.getByLabel('Precio sin IVA'));
  await page.keyboard.type('10');
  await tabular(page.getByRole('button', { name: 'Emitir factura' }));
  await page.keyboard.press('Enter');
  await expect(page.getByRole('dialog', { name: /emitir/i })).toBeVisible();
  await tabular(page.getByRole('button', { name: 'Confirmar y emitir' }));
  await page.keyboard.press('Enter');
  await expect(page.getByRole('status').filter({ hasText: 'Emitida con el número F-' })).toBeVisible();
  await expect(page.getByRole('main', { name: 'Factura' })).toBeFocused();
});
