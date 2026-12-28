import { expect, test } from '@playwright/test';
import { DOS, UNO, enEmpresa, entrar, revisar } from './comun';

const PANTALLAS = [
  ['Inicio', 'Inicio'],  ['Facturas', 'Facturas'], ['Clientes', 'Clientes'], ['Productos', 'Productos y servicios'], ['Libro de facturas', 'Libro de facturas emitidas'],
  ['Registros', 'Registros'], ['Auditoría', 'Auditoría'], ['Ajustes', 'Ajustes'], ['Mi cuenta', 'Mi cuenta'],
] as const;

for (const [nombre, ancho, tema] of [['escritorio', 1360, 'light'], ['oscuro', 1360, 'dark'], ['movil', 390, 'light']] as const) {
  test(`todas las pantallas: ${nombre}`, async ({ page }) => {
    await page.setViewportSize({ width: ancho, height: 844 });
    await page.emulateMedia({ colorScheme: tema, reducedMotion: 'reduce' });
    const foto = (n: string) => page.screenshot({ path: `capturas/${nombre}-${n}.png`, fullPage: true });
    const movil = nombre === 'movil';

    await page.goto('/entrar');
    await expect(page.getByRole('button', { name: 'Administración' })).toBeVisible();
    await revisar(page);
    await foto('entrar');
    await page.getByRole('button', { name: 'Administración' }).click();
    if (!movil) await enEmpresa(page, UNO);

    for (const [enlace, titulo] of PANTALLAS) {
      if (movil) await page.getByRole('button', { name: 'Menú' }).click();
      await page.getByRole('link', { name: enlace, exact: true }).click();
      await expect(page.getByRole('heading', { name: titulo, level: 1, exact: true })).toBeVisible();
      await expect(page.getByText('Cargando…')).toHaveCount(0);
      if (movil) {
        const cortadas = await page.locator('.tabla').evaluateAll((t) => t.filter((e) => e.scrollWidth > e.clientWidth).map((e) => e.getAttribute('aria-label')));
        expect(cortadas, `tablas que no caben en ${enlace}`).toEqual([]);
      }
      await revisar(page);
      await foto(enlace.toLowerCase().replaceAll(' ', '-').replace('í', 'i'));
    }

    if (movil) await page.getByRole('button', { name: 'Menú' }).click();
    await page.getByRole('link', { name: 'Facturas', exact: true }).click();
    await page.getByRole('link', { name: 'F-', exact: false }).last().click();
    await expect(page.locator('.registro').first()).toBeVisible();
    await revisar(page);
    await foto('factura');

    await page.getByRole('link', { name: 'Todas las facturas' }).click();
    await page.getByRole('link', { name: 'Nueva factura' }).click();
    await expect(page.getByRole('listitem', { name: 'Línea 1' })).toBeVisible();
    await revisar(page);
    await foto('nueva-factura');

    await page.goto('/acerca');
    await expect(page.getByText('no tiene declaración responsable')).toBeVisible();
    await expect(page.getByText('CERTIFICADO UNO TELEMATICAS')).toBeVisible();
    await revisar(page);
    await foto('acerca');
  });
}

test('al cambiar de empresa cambian los datos', async ({ page }) => {
  await entrar(page, 'Administración');
  await page.getByRole('link', { name: 'Clientes', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Clientes', level: 1 })).toBeVisible();
  await expect(page.getByRole('cell', { name: DOS, exact: true })).toBeVisible();
  await enEmpresa(page, DOS);
  await page.getByRole('link', { name: 'Clientes', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Clientes', level: 1 })).toBeVisible();
  await expect(page.getByRole('cell', { name: UNO, exact: true })).toBeVisible();
  await expect(page.getByRole('cell', { name: DOS, exact: true })).toHaveCount(0);
});
