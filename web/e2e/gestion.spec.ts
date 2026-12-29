import { expect, test } from '@playwright/test';
import { DOS, entrar, revisar } from './comun';

test('cobrar una factura por partes y ver el cambio en el inicio', async ({ page }) => {
  await entrar(page, 'Facturación');
  const porCobrar = page.getByRole('link', { name: /^Pendiente de cobro/ });
  const antes = await porCobrar.innerText();
  await page.getByRole('link', { name: 'Nueva factura' }).click();
  await page.getByText('Simplificada, sin cliente').click();
  await expect(page.getByLabel('Plazo de pago')).toHaveValue('0');
  await page.getByLabel('Descripción').fill('Arreglo de una silla');
  await page.getByLabel('Precio sin IVA').fill('100');
  await page.getByRole('button', { name: 'Emitir factura' }).click();
  await page.getByRole('button', { name: 'Confirmar y emitir' }).click();

  const cobro = page.getByRole('region', { name: 'Cobro', exact: true });
  await expect(cobro).toContainText('121,00 €');
  await cobro.getByRole('button', { name: 'Anotar cobro' }).click();
  await expect(page.getByLabel('Importe')).toHaveValue('121,00');
  await page.getByLabel('Importe').fill('500');
  await page.getByRole('button', { name: 'Guardar', exact: true }).click();
  await expect(page.getByText('Es más de lo que queda pendiente')).toBeVisible();
  await revisar(page);
  await page.getByLabel('Importe').fill('21');
  await page.getByLabel('Cómo').selectOption('Efectivo');
  await page.getByRole('button', { name: 'Guardar', exact: true }).click();
  await expect(cobro).toContainText('Cobrada en parte');
  await expect(cobro).toContainText('100,00 €');

  await page.getByRole('link', { name: 'Inicio', exact: true }).click();
  await expect(porCobrar).toBeVisible();
  expect(await porCobrar.innerText()).not.toBe(antes);
  await page.goBack();
  await cobro.getByRole('button', { name: 'Anotar cobro' }).click();
  await page.getByRole('button', { name: 'Guardar', exact: true }).click();
  await expect(cobro).toContainText('Cobrada');
  await expect(cobro.getByRole('button', { name: 'Anotar cobro' })).toHaveCount(0);
  await cobro.getByRole('button', { name: /^Quitar/ }).first().click();
  await expect(cobro).toContainText('Cobrada en parte');
  await page.getByRole('button', { name: 'Deshacer' }).last().click();
  await expect(cobro.getByRole('button', { name: 'Anotar cobro' })).toHaveCount(0);
  await revisar(page);
});

test('desde el inicio se llega a lo que falta por cobrar', async ({ page }) => {
  await entrar(page, 'Consulta');
  await page.getByRole('link', { name: /^Pendiente de cobro/ }).click();
  await expect(page.getByLabel('Estado')).toHaveValue('cobro:PENDIENTE');
  await expect(page.locator('tbody tr').first()).toContainText(/Pendiente|Cobrada en parte|Vencida/);
  await page.locator('tbody a').first().click();
  await expect(page.getByRole('region', { name: 'Cobro', exact: true })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Anotar cobro' })).toHaveCount(0);
});

test('crear un usuario, entrar con él y cambiar su contraseña', async ({ page }) => {
  const correo = `persona-${Date.now()}@ejemplo.test`;
  await entrar(page, 'Administración', DOS);
  await page.getByRole('link', { name: 'Ajustes', exact: true }).click();
  await page.getByRole('button', { name: 'Crear usuario' }).click();
  const ventana = page.getByRole('dialog');
  await ventana.getByLabel('Nombre').fill('Persona nueva');
  await ventana.getByLabel('Su correo').fill(correo);
  await ventana.getByLabel('Contraseña para empezar').fill('corta');
  await ventana.getByRole('button', { name: 'Crear usuario' }).click();
  await expect(ventana.getByText('Al menos 10 caracteres', { exact: true })).toBeVisible();
  await revisar(page);
  await ventana.getByLabel('Contraseña para empezar').fill('la-primera-clave');
  await ventana.getByRole('button', { name: 'Crear usuario' }).click();
  await expect(page.getByText('Persona nueva ya puede entrar')).toBeVisible();
  await page.getByRole('button', { name: 'Salir' }).click();

  const conClave = async (clave: string) => {
    await expect(page.getByRole('heading', { name: 'Entrar en huella' })).toBeVisible(); // al salir, Ajustes tarda en irse
    await page.getByLabel('Correo').fill(correo);
    await page.getByLabel('Contraseña').fill(clave);
    await page.getByRole('button', { name: 'Entrar', exact: true }).click();
  };
  await conClave('la-primera-clave');
  await page.getByRole('link', { name: 'Mi cuenta' }).click();
  await expect(page.getByRole('button', { name: 'Nueva empresa' })).toHaveCount(0); // no administra ninguna
  await page.getByLabel('Contraseña de ahora').fill('la-primera-clave');
  await page.getByLabel('Contraseña nueva').fill('la-segunda-clave');
  await page.getByLabel('Repite la nueva').fill('otra-cosa');
  await page.getByRole('button', { name: 'Cambiar contraseña' }).click();
  await expect(page.getByText('No coincide con la nueva')).toBeVisible();
  await page.getByLabel('Repite la nueva').fill('la-segunda-clave');
  await page.getByRole('button', { name: 'Cambiar contraseña' }).click();
  await expect(page.getByText('Contraseña cambiada')).toBeVisible();
  await page.getByRole('button', { name: 'Salir' }).click();
  await conClave('la-primera-clave');
  await expect(page.getByRole('alert')).toContainText('no son correctos');
  await conClave('la-segunda-clave');
  await expect(page.getByRole('heading', { name: 'Inicio', level: 1 })).toBeVisible();
});

test('en la demo, una empresa nueva también pide un NIF de ejemplo', async ({ page }) => {
  await entrar(page, 'Administración');
  await page.getByRole('link', { name: 'Mi cuenta' }).click();
  await page.getByRole('button', { name: 'Nueva empresa' }).click();
  const ventana = page.getByRole('dialog');
  await ventana.getByLabel('NIF').fill('0'.repeat(8) + 'T');
  await ventana.getByLabel('Nombre o razón social').fill('Taller nuevo');
  await ventana.getByLabel('Domicilio').fill('Calle Mayor, 1');
  await ventana.getByLabel('Código postal').fill('28013');
  await ventana.getByLabel('Municipio').fill('Madrid');
  await ventana.getByRole('button', { name: 'Crear empresa' }).click();
  await expect(ventana.getByText('En la demo solo se admiten los NIF de ejemplo')).toBeVisible();
  await revisar(page);
});

test('la ficha de un cliente lleva a sus facturas y a hacerle otra', async ({ page }) => {
  await entrar(page, 'Facturación');
  await page.getByRole('link', { name: 'Clientes', exact: true }).click();
  await page.getByRole('link', { name: DOS }).click();
  await expect(page.getByRole('heading', { name: DOS, level: 1 })).toBeVisible();
  await expect(page.getByText('Pendiente de cobro')).toBeVisible();
  await expect(page.getByRole('region', { name: 'Sus facturas', exact: true })).toContainText('F-');
  await revisar(page);
  await page.getByRole('link', { name: 'Nueva factura' }).click();
  await expect(page.getByRole('combobox', { name: 'Cliente', exact: true })).toHaveValue(DOS);
});
