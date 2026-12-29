import { Component, inject, input, signal, viewChild } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Api } from '../comun/api';
import { Avisos } from '../comun/avisos';
import { Dialogo } from '../comun/dialogo';
import { euros, fecha } from '../comun/formato';
import { Espera, leer } from '../comun/leer';
import { Sesion } from '../comun/sesion';
import { Cliente, FacturaResumen, NOMBRE_COBRO, NOMBRE_ESTADO, Pagina, Sumas } from '../comun/tipos';
import { FormularioCliente } from './formulario-cliente';

@Component({
  selector: 'h-ficha-cliente',
  imports: [Dialogo, Espera, FormularioCliente, RouterLink],
  template: `
    <p class="volver"><a routerLink="..">‹ Clientes</a></p>
    <h-espera [de]="cliente" />
    @if (cliente.datos(); as c) {
      <div class="cabecera">
        <div>
          <h1>{{ c.nombre }}</h1>
          <p>NIF {{ c.nif }} · {{ c.domicilio }}, {{ c.codigoPostal }} {{ c.municipio }}</p>
        </div>
        @if (sesion.escribe()) {
          <div class="botones">
            <a class="boton principal al-pulgar" routerLink="../../facturas/nueva" [queryParams]="{ clienteId: c.id }">Nueva factura</a>
            <button type="button" class="boton" (click)="abierto.set(true); ventana().abrir()">Cambiar sus datos</button>
          </div>
        }
      </div>
      @if (sumas.datos(); as s) {
        <dl class="cifras dos">
          <div class="debe"><dt>Pendiente de cobro</dt><dd>{{ euros(s.pendiente) }}</dd></div>
          <div><dt>Vencido</dt><dd class="menor" [class.mal]="s.vencido !== '0.00'">{{ euros(s.vencido) }}</dd></div>
          <div><dt>Facturado, con IVA</dt><dd class="menor">{{ euros(s.total) }}</dd></div>
        </dl>
      }
      <section aria-labelledby="sus-facturas">
        <h2 id="sus-facturas">Sus facturas</h2>
        <h-espera [de]="facturas" />
        @if (facturas.datos(); as p) {
          @if (p.elementos.length) {
            <div class="tabla" tabindex="0" role="region" aria-label="Lista de sus facturas">
              <table>
                <thead><tr><th>Número</th><th class="solo-ancho">Fecha</th><th class="solo-ancho">Vence</th><th>Estado</th><th class="importe">Total</th><th class="importe solo-ancho">Pendiente</th></tr></thead>
                <tbody>
                  @for (f of p.elementos; track f.id) {
                    <tr>
                      <td class="num"><a [routerLink]="['../../facturas', f.id]">{{ f.numero ?? 'Sin número' }}</a><span class="solo-movil suave">{{ fecha(f.fechaExpedicion) }}</span></td>
                      <td class="num solo-ancho">{{ fecha(f.fechaExpedicion) || '–' }}</td>
                      <td class="num solo-ancho">{{ fecha(f.vencimiento) || '–' }}</td>
                      <td><span class="etiqueta {{ f.cobro ?? f.estado }}">{{ f.cobro ? nombreCobro[f.cobro] : nombreEstado[f.estado] }}</span></td>
                      <td class="importe">{{ euros(f.total) }}</td>
                      <td class="importe solo-ancho">{{ f.pendiente && f.pendiente !== '0.00' ? euros(f.pendiente) : '–' }}</td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
            @if (p.total > p.elementos.length) { <p class="todas"><a routerLink="../../facturas" [queryParams]="{ clienteId: c.id }">Ver sus {{ p.total }} facturas</a></p> }
          } @else {
            <div class="vacio"><h2>Aún no le has facturado</h2><p>Su primera factura aparecerá aquí.</p></div>
          }
        }
      </section>
    }
    <h-dialogo titulo="Cambiar cliente" (cerrado)="abierto.set(false)">
      @if (abierto()) {
        <p class="suave explica">Las facturas ya emitidas conservan los datos que tenían.</p>
        <h-formulario-cliente [cliente]="cliente.datos() ?? null" [alGuardar]="guardado" (cancelado)="ventana().cerrar()" />
      }
    </h-dialogo>
  `,
  styles: `
    h1 { overflow-wrap: anywhere; }
    h2 { margin-bottom: var(--e2); }
    .todas { padding-top: var(--e3); }
    .explica { margin-bottom: var(--e4); }
    .menor { line-height: 2.5rem !important; }
    @media (max-width: 48rem) {
      .cifras > .debe { grid-column: 1 / -1; }
      .cifras > :nth-child(2) { padding-left: 0; border-left: 0; }
      .cifras > :nth-child(3) { padding-left: var(--e4); border-left: 1px solid var(--linea); }
    }
  `,
})
export class FichaCliente {
  protected readonly sesion = inject(Sesion);
  private readonly api = inject(Api);
  private readonly avisos = inject(Avisos);
  protected readonly ventana = viewChild.required(Dialogo);

  readonly clienteId = input.required<string>();
  protected readonly cliente = leer<Cliente>(() => this.api.ruta(`/clientes/${this.clienteId()}`));
  protected readonly facturas = leer<Pagina<FacturaResumen>>(() => this.api.ruta(`/facturas?clienteId=${this.clienteId()}&size=20`));
  protected readonly sumas = leer<Sumas>(() => this.api.ruta(`/facturas/sumas?clienteId=${this.clienteId()}`));
  protected readonly abierto = signal(false);

  protected readonly nombreCobro = NOMBRE_COBRO;
  protected readonly nombreEstado = NOMBRE_ESTADO;
  protected readonly euros = euros;
  protected readonly fecha = fecha;

  protected readonly guardado = (cliente: Cliente): void => {
    this.ventana().cerrar();
    this.avisos.bien(`Guardado: ${cliente.nombre}`);
    this.cliente.repetir();
  };
}
