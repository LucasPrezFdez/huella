import { Component, inject, signal } from '@angular/core';
import { Api } from '../comun/api';
import { instante, numero } from '../comun/formato';
import { Espera, leer } from '../comun/leer';
import { Paginador } from '../comun/paginador';
import { Evento, NOMBRE_FACTURA, Pagina, TipoFactura } from '../comun/tipos';

@Component({
  selector: 'h-auditoria',
  imports: [Espera, Paginador],
  template: `
    <div class="cabecera">
      <div>
        <h1>Auditoría</h1>
        <p>Quién hizo qué y cuándo. Nadie puede cambiar ni borrar estas anotaciones desde la aplicación.</p>
      </div>
    </div>
    <h-espera [de]="lista" />
    @if (lista.datos(); as p) {
      @if (p.elementos.length) {
        <div class="tabla" tabindex="0" role="region" aria-label="Anotaciones">
          <table>
            <thead><tr><th class="solo-ancho">Cuándo</th><th class="solo-ancho">Quién</th><th>Qué</th><th>Detalle</th></tr></thead>
            <tbody>
              @for (e of p.elementos; track e.id) {
                <tr><td class="num solo-ancho">{{ instante(e.cuando) }}</td><td class="solo-ancho">{{ e.usuario }}</td><td class="accion">{{ e.accion }}<span class="solo-movil suave">{{ instante(e.cuando) }}, {{ e.usuario }}</span></td><td class="detalle">{{ conComa(e.detalle) }}</td></tr>
              }
            </tbody>
          </table>
        </div>
        <h-paginador [(pagina)]="pagina" [paginas]="p.paginas" />
      } @else {
        <div class="vacio"><h2>Todavía no hay anotaciones</h2></div>
      }
    }
  `,
  styles: ` .detalle { overflow-wrap: anywhere; min-width: 8rem; } .accion { font-weight: 500; } .accion span { font-weight: 400; } td { padding-block: var(--e2); } `,
})
export class Auditoria {
  private readonly api = inject(Api);
  protected readonly pagina = signal(0);
  protected readonly lista = leer<Pagina<Evento>>(() => this.api.ruta(`/auditoria?page=${this.pagina()}&size=50`));
  protected readonly instante = instante;
  /** El servidor anota los importes con punto: `F-1: 21.00 €` → `F-1: 21,00 €` */
  protected readonly conComa = (detalle: string) => NOMBRE_FACTURA[detalle as TipoFactura] ?? detalle.replace(/(?<![\d.])-?\d+\.\d{2}(?= €)/g, numero);
}
