import AxeBuilder from '@axe-core/playwright';
import { Locator, Page, expect } from '@playwright/test';

export type Quien = 'Administración' | 'Facturación' | 'Consulta';
export const UNO = 'CERTIFICADO UNO TELEMATICAS';
export const DOS = 'CERTIFICADO DOS TELEMATICAS';

/** Entra con un usuario de ejemplo y se queda en la empresa que se pide. */
export async function entrar(page: Page, quien: Quien, empresa = UNO): Promise<void> {
  await page.goto('/');
  await page.getByRole('button', { name: new RegExp(`^${quien}`) }).click();
  await expect(page.getByRole('heading', { name: 'Inicio', level: 1 })).toBeVisible();
  await enEmpresa(page, empresa);
}

export async function enEmpresa(page: Page, empresa: string): Promise<void> {
  const activa = page.getByRole('region', { name: 'Empresa activa' });
  if (!(await activa.getByText(empresa).isVisible())) await page.getByLabel('Cambiar de empresa').selectOption({ label: empresa });
  await expect(activa).toContainText(empresa);
}

/** Escribe en el buscador de clientes y elige el que sale. */
export async function elegirCliente(page: Page, texto: string, nombre: string): Promise<Locator> {
  const campo = page.getByLabel('Cliente', { exact: true });
  await campo.fill(texto);
  await page.getByRole('listbox', { name: 'Clientes' }).getByRole('option', { name: nombre }).click();
  await expect(campo).toHaveValue(nombre);
  return campo;
}

/** Sin ningún fallo de accesibilidad de los que axe sabe ver, graves o no, y sin desplazamiento horizontal. */
export async function revisar(page: Page): Promise<void> {
  await page.emulateMedia({ reducedMotion: 'reduce' }); // a medio aparecer, un aviso no tiene su contraste
  const { violations } = await new AxeBuilder({ page }).analyze();
  expect(violations.map((v) => `${v.impact} ${v.id}: ${v.nodes.map((n) => n.target.join(' ')).join(' | ')}`)).toEqual([]);
  const sobra = await page.evaluate(() => document.documentElement.scrollWidth - document.documentElement.clientWidth);
  expect(sobra, 'la página no se desplaza de lado').toBeLessThanOrEqual(0);
}
