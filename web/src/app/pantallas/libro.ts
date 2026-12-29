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
      <a class="boton principal" [href]="api.ruta('/libro.csv?' + consulta())" download>Descargar CSV</a>
    </div>
    <div class="filtros">
      <h-campo etiqueta="Año" [opciones]="anios" [(valor)]="anio" />
      <fieldset class="opciones">
        <legend class="solo-lector">Trimestre</legend>
        @for (t of [1, 2, 3, 4]; track t) {
          <label><input type="radio" name="trimestre" [checked]="t === trimestre()" (change)="trimestre.set(t)" />{{ t }}.º<span class="solo-ancho">&nbsp;trimestre</span></label>
        }
      </fieldset>
      <h-campo etiqueta="Desde" tipo="date" [(valor)]="desde" />
      <h-campo etiqueta="Hasta" tipo="date" [(valor)]="hasta" [error]="errorHasta()" />
    </div>
    @if (!errorHasta()) { <h-espera [de]="libro" /> }
    @if (libro.datos(); as l) {
      @if (l.filas.length) {
        <dl class="cifras dos">
          <div><dt>Base</dt><dd class="menor">{{ euros(l.base) }}</dd></div>
          <div><dt>Cuota de IVA</dt><dd class="menor">{{ euros(l.cuota) }}</dd></div>
          <div><dt>Total facturado</dt><dd class="menor">{{ euros(l.total) }}</dd></div>
          <div><dt>Retenciones</dt><dd class="menor">{{ euros(l.retencion) }}</dd></div>
        </dl>
        @if (conPruebas()) { <p class="nota">Hay facturas de una serie de pruebas y están sumando. Anúlalas para que dejen de contar.</p> }
        <div class="tabla" tabindex="0" role="region" aria-label="Libro de facturas">
          <table>
            <thead><tr><th class="solo-ancho">Fecha</th><th>Número</th><th class="solo-ancho">Cliente</th><th class="importe">Base</th><th class="importe solo-ancho">IVA</th><th class="importe">Cuota</th></tr></thead>
            <tbody>
              @for (f of l.filas; track $index) {
                <tr [class.anulada]="f.anulada">
                  <td class="num solo-ancho">{{ fecha(f.fecha) }}</td>
                  <td class="num"><a [routerLink]="['../facturas', f.facturaId]">{{ f.numero }}</a> @if (f.anulada) { <span class="etiqueta ANULADA">Anulada</span> }<span class="solo-movil suave">{{ fecha(f.fecha) }}, IVA {{ porcentaje(f.tipoIva) }}</span></td>
                  <td class="solo-ancho">{{ f.cliente || 'Sin cliente' }} <span class="suave chico">{{ f.nif }}</span></td>
                  <td class="importe cifra-anulable">{{ euros(f.base) }}</td>
                  <td class="importe solo-ancho">{{ porcentaje(f.tipoIva) }}</td>
                  <td class="importe cifra-anulable">{{ euros(f.cuota) }}</td>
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
    .nota { margin-bottom: var(--e6); }
    .filtros { align-items: end; margin-bottom: var(--e6); }
    .anulada .cifra-anulable { text-decoration: line-through; color: var(--texto-2); }
    .etiqueta { margin-left: var(--e2); }
    .opciones label { display: flex; }
    @media (max-width: 48rem) { td .etiqueta { display: block; width: fit-content; margin-left: 0; } .filtros h-campo { flex: 1 1 8rem; min-width: 0; } }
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
