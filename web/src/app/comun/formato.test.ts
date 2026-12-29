import assert from 'node:assert/strict';
import { test } from 'node:test';
import { aDecimal, crestas, euros, fecha, fechasDe, instante, menos, momento, numero, plazo, porcentaje, precio, sumarDias, trimestreDe } from './formato.ts';

test('los números se enseñan en español sin perder cifras', () => {
  assert.equal(numero('1234567.89'), '1.234.567,89');
  assert.equal(numero('-240.00'), '−240,00');
  assert.equal(numero('999999999999.99'), '999.999.999.999,99');
  assert.equal(numero('0.012345'), '0,012345');
  assert.equal(euros('12.10'), '12,10 €');
  assert.equal(precio('45'), '45,00 €');
  assert.equal(precio('0.012345'), '0,012345 €');
  assert.equal(menos('81.00'), '−81,00 €');
  assert.equal(menos('-81.00'), '81,00 €');
  assert.equal(menos('0.00'), '0,00 €');
  assert.equal(porcentaje('21.00'), '21 %');
  assert.equal(porcentaje('10.00'), '10 %');
  assert.equal(porcentaje('5.50'), '5,5 %');
  assert.equal(porcentaje('0.00'), '0 %');
  assert.equal(porcentaje('10'), '10 %');
});

test('lo que escribe una persona se convierte en decimal, o se rechaza', () => {
  for (const [texto, decimal] of [
    ['1,5', '1.5'], ['1.5', '1.5'], ['1.500', '1500'], ['0.500', '0.500'], ['-0.125', '-0.125'], ['1.500,25', '1500.25'], ['12', '12'], [' 1 000 ', '1000'],
    [',5', '0.5'], ['-3', '-3'], ['0', '0'], ['3,', '3'], ['0.012345', '0.012345'],
  ] as const) assert.equal(aDecimal(texto), decimal, texto);
  for (const texto of ['', '-', 'abc', '1,2,3', '1.2.3', '1.50,2', '1e3', ',']) assert.equal(aDecimal(texto), null, texto);
});

test('fechas y trimestres', () => {
  assert.equal(fecha('2026-12-28'), '28/12/2026');
  assert.equal(fecha(null), '');
  assert.equal(momento('2026-12-28T12:00:05+01:00'), '28/12/2026, 12:00:05');
  assert.match(instante('2026-12-28T11:00:05Z'), /^28\/12\/2026, 12:00:05$/);
  assert.deepEqual(trimestreDe(new Date(2026, 11, 28)), { anio: 2026, trimestre: 4 });
  assert.deepEqual(fechasDe({ anio: 2027, trimestre: 1 }), { desde: '2027-01-01', hasta: '2027-03-31' });
  assert.deepEqual(fechasDe({ anio: 2026, trimestre: 2 }), { desde: '2026-04-01', hasta: '2026-06-30' });
});

test('cada huella tiene su dibujo, y siempre el mismo', () => {
  const una = '3C464DAF61ACB827C65FDA19F352A4E3BDC2C640E9E9FC4CC058073F38F12F60';
  const otra = 'F7B94CFD8924EDFF273501B01EE5153E4CE8F259766F88CF6ACB8935802A2B97';
  assert.deepEqual(crestas(una), crestas(una));
  assert.notDeepEqual(crestas(una), crestas(otra));
});

test('el plazo de un vencimiento se dice en días', () => {
  assert.equal(plazo('2026-12-29', '2026-12-29'), 'Vence hoy');
  assert.equal(plazo('2026-12-30', '2026-12-29'), 'Vence en 1 día');
  assert.equal(plazo('2027-01-28', '2026-12-29'), 'Vence en 30 días');
  assert.equal(plazo('2026-12-28', '2026-12-29'), '1 día de retraso');
  assert.equal(plazo('2026-03-01', '2026-04-01'), '31 días de retraso'); // con un cambio de hora por medio
  assert.equal(plazo(null, '2026-12-29'), 'Sin vencimiento');
  assert.equal(sumarDias('2028-02-28', 2), '2028-03-01');
});
