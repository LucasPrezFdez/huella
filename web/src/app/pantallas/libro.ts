import { Component, computed, inject, linkedSignal, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Api, erroresDe } from '../comun/api';
import { Campo } from '../comun/campo';
import { euros, fecha, fechasDe, porcentaje, trimestreDe } from '../comun/formato';
import { Espera, leer } from '../comun/leer';
import { Libro } from '../comun/tipos';

@Component({
  selector: 'h-libro',
  imports: [RouterLink, Campo, Espera],
  template: `
    <div class="cabecera">
      <div>
        <h1>Libro de facturas emitidas</h1>
        <p>Una fila por factura y tipo de IVA. Las anuladas se ven, pero no suman.</p>
      </div>
      <a class="boton" [href]="api.ruta('/libro.csv?' + consulta())" download>Descargar CSV</a>
    </div>
    <div class="filtros">
      <h-campo etiqueta="Año" [opciones]="anios" [(valor)]="anio" />
      <fieldset class="opciones">
        <legend class="solo-lector">Trimestre</legend>
        @for (t of [1, 2, 3, 4]; track t) {
          <label><input type="radio" name="trimestre" [checked]="t === trimestre()" (change)="trimestre.set(t)" />{{ t }}.º trimestre</label>
        }
      </fieldset>
      <h-campo etiqueta="Desde" tipo="date" [(valor)]="desde" />
      <h-campo etiqueta="Hasta" tipo="date" [(valor)]="hasta" [error]="errorHasta()" />
    </div>
    @if (!errorHasta()) { <h-espera [de]="libro" /> }
    @if (libro.datos(); as l) {
      @if (l.filas.length) {
        <dl class="sumas num">
          <div><dt>Base</dt><dd>{{ euros(l.base) }}</dd></div>
          <div><dt>Cuota de IVA</dt><dd>{{ euros(l.cuota) }}</dd></div>
          <div><dt>Total facturado</dt><dd>{{ euros(l.total) }}</dd></div>
          <div><dt>Retenciones</dt><dd>{{ euros(l.retencion) }}</dd></div>
        </dl>
        @if (conPruebas()) { <p class="nota">Hay facturas de una serie de pruebas y están sumando. Anúlalas para que dejen de contar.</p> }
        <div class="tabla" tabindex="0" role="region" aria-label="Libro de facturas">
          <table>
            <thead><tr><th class="solo-ancho">Fecha</th><th>Número</th><th class="solo-ancho">Cliente</th><th class="derecha">Base</th><th class="derecha solo-ancho">IVA</th><th class="derecha">Cuota</th></tr></thead>
            <tbody>
              @for (f of l.filas; track $index) {
                <tr [class.anulada]="f.anulada">
                  <td class="num solo-ancho">{{ fecha(f.fecha) }}</td>
                  <td class="num"><a [routerLink]="['../facturas', f.facturaId]">{{ f.numero }}</a> @if (f.anulada) { <span class="etiqueta ANULADA">Anulada</span> }<span class="solo-movil suave chico">{{ fecha(f.fecha) }}, IVA {{ porcentaje(f.tipoIva) }}</span></td>
                  <td class="solo-ancho">{{ f.cliente || 'Sin cliente' }} <span class="suave chico">{{ f.nif }}</span></td>
                  <td class="derecha num importe">{{ euros(f.base) }}</td>
                  <td class="derecha num solo-ancho">{{ porcentaje(f.tipoIva) }}</td>
                  <td class="derecha num importe">{{ euros(f.cuota) }}</td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      } @else {
        <div class="vacio"><h2>No hay facturas en esas fechas</h2><p>Elige otro trimestre u otras fechas.</p></div>
      }
    }
  `,
  styles: `
    .nota { margin-bottom: 1.5rem; }
    .anulada .importe { text-decoration: line-through; color: var(--suave); }
    .sumas { display: grid; grid-template-columns: repeat(auto-fit, minmax(9.5rem, 1fr)); gap: 1rem 2rem; margin: 1.75rem 0 2rem; }
    dt { color: var(--suave); }
    dd { font-size: clamp(1.375rem, 1rem + 1.4vw, 2rem); line-height: 1.2; font-weight: 700; font-stretch: 112%; letter-spacing: -0.02em; }
    @media (max-width: 40rem) { td .etiqueta { display: block; width: fit-content; margin-left: 0; } .sumas { grid-template-columns: 1fr 1fr; } }
  `,
})
export class PantallaLibro {
  protected readonly api = inject(Api);
  private readonly hoy = trimestreDe(new Date());

  protected readonly anios = Array.from({ length: 6 }, (_, i) => String(this.hoy.anio - i)).map((valor) => ({ valor, texto: valor }));
  protected readonly anio = signal(String(this.hoy.anio));
  protected readonly trimestre = signal(this.hoy.trimestre);
  private readonly periodo = computed(() => fechasDe({ anio: Number(this.anio()), trimestre: this.trimestre() }));
  // Elegir un trimestre pone las fechas, y después se pueden ajustar.
  protected readonly desde = linkedSignal(() => this.periodo().desde);
  protected readonly hasta = linkedSignal(() => this.periodo().hasta);

  protected readonly consulta = computed(() => new URLSearchParams({ desde: this.desde(), hasta: this.hasta() }).toString());
  protected readonly libro = leer<Libro>(() => (this.desde() && this.hasta() ? this.api.ruta(`/libro?${this.consulta()}`) : undefined));
  protected readonly conPruebas = computed(() => !!this.libro.datos()?.filas.some((f) => !f.anulada && f.numero.startsWith('PRU')));
  protected readonly errorHasta = computed(() => erroresDe(this.libro.error())['hasta']);

  protected readonly euros = euros;
  protected readonly fecha = fecha;
  protected readonly porcentaje = porcentaje;
}
