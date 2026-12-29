import { Component, inject, input } from '@angular/core';
import { euros, fecha, menos, numero, porcentaje, precio } from '../comun/formato';
import { Sesion } from '../comun/sesion';
import { Factura, NOMBRE_FACTURA } from '../comun/tipos';

/** Lo que se lee en una factura, en el mismo orden que en su PDF. Sirve para verla y para la vista previa del editor. */
export type DatosDeHoja = Pick<Factura, 'tipo' | 'serie' | 'numero' | 'fechaExpedicion' | 'fechaOperacion' | 'diasPago' | 'vencimiento' | 'cliente' | 'emisor' | 'retencion' | 'lineas' | 'totales'>;

@Component({
  selector: 'h-hoja-factura',
  template: `
    @let f = factura();
    <header>
      <h2>{{ nombreFactura[f.tipo] }}</h2>
      <dl class="datos">
        <dt>Número</dt><dd>{{ f.numero ?? 'Al emitirla' }}</dd>
        <dt>Expedida</dt><dd>{{ f.fechaExpedicion ? fecha(f.fechaExpedicion) : 'Al emitirla' }}</dd>
        @if (f.fechaOperacion) { <dt>Operación</dt><dd>{{ fecha(f.fechaOperacion) }}</dd> }
        @if (f.vencimiento) { <dt>Vence</dt><dd>{{ fecha(f.vencimiento) }}</dd> }
        @else if (f.diasPago !== null) { <dt>Vence</dt><dd>{{ f.diasPago === 0 ? 'El mismo día' : 'A los ' + f.diasPago + ' días' }}</dd> }
      </dl>
    </header>
    <div class="partes">
      <div>
        <h3>Emisor</h3>
        @if (f.emisor; as e) { <p><strong>{{ e.nombre }}</strong><br />NIF {{ e.nif }}<br />{{ e.direccion }}</p> }
        @else if (sesion.empresa(); as e) { <p><strong>{{ e.razonSocial }}</strong><br />NIF {{ e.nif }}</p> }
      </div>
      <div>
        <h3>Cliente</h3>
        @if (f.cliente; as c) { <p><strong>{{ c.nombre }}</strong><br />NIF {{ c.nif }}<br />{{ c.direccion }}</p> }
        @else if (f.tipo === 'F2' || f.tipo === 'R5') { <p class="suave">Las simplificadas van sin cliente.</p> }
        @else { <p class="falta">Falta elegir el cliente</p> }
      </div>
    </div>
    <div class="tabla" tabindex="0" role="region" aria-label="Líneas de la factura">
      <table>
        <thead>
          <tr><th>Descripción</th><th class="importe solo-ancho">Cantidad</th><th class="importe solo-ancho">Precio sin IVA</th><th class="importe solo-ancho">Dto.</th><th class="importe solo-ancho">IVA</th><th class="importe">Importe</th></tr>
        </thead>
        <tbody>
          @for (l of f.lineas; track $index) {
            <tr>
              <td class="descripcion">
                {{ l.descripcion }}
                <span class="solo-movil suave">{{ numero(l.cantidad) }} × {{ precio(l.precio) }}{{ l.descuento === '0' ? '' : ' − ' + porcentaje(l.descuento) }}, IVA {{ porcentaje(l.tipoIva) }}</span>
              </td>
              <td class="importe solo-ancho">{{ numero(l.cantidad) }}</td>
              <td class="importe solo-ancho">{{ precio(l.precio) }}</td>
              <td class="importe solo-ancho">{{ l.descuento === '0' ? '–' : porcentaje(l.descuento) }}</td>
              <td class="importe solo-ancho">{{ porcentaje(l.tipoIva) }}</td>
              <td class="importe">{{ euros(l.importe) }}</td>
            </tr>
          } @empty {
            <tr><td colspan="6" class="suave">Sin líneas todavía</td></tr>
          }
        </tbody>
      </table>
    </div>
    <dl class="totales">
      @for (d of f.totales.desgloses; track d.tipoIva) {
        <dt>Base al {{ porcentaje(d.tipoIva) }}</dt><dd>{{ euros(d.base) }}</dd>
        <dt>IVA al {{ porcentaje(d.tipoIva) }}</dt><dd>{{ euros(d.cuota) }}</dd>
      }
      @if (f.retencion !== '0') {
        <dt>Total</dt><dd>{{ euros(f.totales.total) }}</dd>
        <dt>Retención de IRPF, {{ porcentaje(f.retencion) }}</dt><dd>{{ menos(f.totales.retencion) }}</dd>
      }
      <dt class="final">{{ f.retencion === '0' ? 'Total' : 'A pagar' }}</dt><dd class="final">{{ euros(f.totales.aPagar) }}</dd>
    </dl>
  `,
  styles: `
    :host { display: block; min-width: 0; }
    header { display: flex; flex-wrap: wrap; justify-content: space-between; gap: var(--e4); padding-bottom: var(--e4); border-bottom: 1px solid var(--texto); }
    h2 { font: 600 var(--letra-20); }
    h3 { color: var(--texto-2); font: 500 var(--letra-12); }
    strong { font-weight: 600; }
    .partes { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 14rem), 1fr)); gap: var(--e4); margin: var(--e4) 0 var(--e6); overflow-wrap: anywhere; }
    .falta { color: var(--pendiente); font-weight: 500; }
    .descripcion { min-width: 9rem; overflow-wrap: anywhere; }
    .totales { display: grid; grid-template-columns: max-content max-content; justify-content: end; gap: var(--e1) var(--e8); margin-top: var(--e4); text-align: right; }
    .totales dt { color: var(--texto-2); }
    .totales .final { padding-top: var(--e2); color: var(--texto); font: 600 var(--letra-20); }
  `,
})
export class HojaFactura {
  protected readonly sesion = inject(Sesion);
  readonly factura = input.required<DatosDeHoja>();
  protected readonly nombreFactura = NOMBRE_FACTURA;
  protected readonly euros = euros;
  protected readonly fecha = fecha;
  protected readonly menos = menos;
  protected readonly numero = numero;
  protected readonly precio = precio;
  protected readonly porcentaje = porcentaje;
}
