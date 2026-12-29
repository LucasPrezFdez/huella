import { Component, computed, inject, input } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Api } from '../comun/api';
import { Campo } from '../comun/campo';
import { euros, fecha } from '../comun/formato';
import { Espera, leer } from '../comun/leer';
import { Paginador } from '../comun/paginador';
import { Sesion } from '../comun/sesion';
import { FacturaResumen, NOMBRE_COBRO, NOMBRE_ESTADO, NOMBRE_FACTURA, Pagina } from '../comun/tipos';

const FILTROS = [
  { valor: '', texto: 'Todas' },
  { valor: 'BORRADOR', texto: 'Borradores' },
  { valor: 'EMITIDA', texto: 'Emitidas' },
  { valor: 'cobro:PENDIENTE', texto: 'Por cobrar' },
  { valor: 'cobro:VENCIDA', texto: 'Vencidas' },
  { valor: 'ANULADA', texto: 'Anuladas' },
  { valor: 'DESCARTADA', texto: 'Descartadas' },
];
const texto = (valor?: string) => valor ?? '';

@Component({
  selector: 'h-facturas',
  imports: [RouterLink, Campo, Espera, Paginador],
  template: `
    <div class="cabecera">
      <h1>Facturas</h1>
      @if (sesion.escribe()) { <a class="boton principal" routerLink="nueva">Nueva factura</a> }
    </div>
    <div class="filtros">
      <fieldset class="opciones">
        <legend class="solo-lector">Estado</legend>
        @for (f of filtros; track f.valor) {
          <label><input type="radio" name="estado" [checked]="f.valor === elegido()" (change)="elegir(f.valor)" />{{ f.texto }}</label>
        }
      </fieldset>
      <h-campo class="buscar" etiqueta="Buscar por número o cliente" tipo="search" [valor]="buscado()" (valorChange)="buscar($event)" />
    </div>
    <h-espera [de]="lista" />
    @if (lista.datos(); as p) {
      @if (p.elementos.length) {
        <div class="tabla" tabindex="0" role="region" aria-label="Lista de facturas">
          <table>
            <thead><tr><th>Número</th><th class="solo-ancho">Cliente</th><th class="solo-ancho">Fecha</th><th class="solo-ancho">Vence</th><th class="solo-ancho">Tipo</th><th class="solo-ancho">Estado</th><th class="derecha">Total</th></tr></thead>
            <tbody>
              @for (f of p.elementos; track f.id) {
                <tr>
                  <td>
                    <a class="num" [routerLink]="f.id">{{ f.numero ?? 'Sin número' }}</a>
                    <div class="solo-movil">
                      <p class="suave chico">{{ f.cliente ?? 'Sin cliente' }}</p>
                      <span class="etiqueta {{ f.cobro ?? f.estado }}">{{ f.cobro ? nombreCobro[f.cobro] : nombreEstado[f.estado] }}</span>
                    </div>
                  </td>
                  <td class="solo-ancho">{{ f.cliente ?? 'Sin cliente' }}</td>
                  <td class="num solo-ancho">{{ fecha(f.fechaExpedicion) }}</td>
                  <td class="num solo-ancho">{{ fecha(f.vencimiento) }}</td>
                  <td class="solo-ancho">{{ nombreFactura[f.tipo] }}</td>
                  <td class="solo-ancho"><span class="etiqueta {{ f.cobro ?? f.estado }}">{{ f.cobro ? nombreCobro[f.cobro] : nombreEstado[f.estado] }}</span></td>
                  <td class="derecha num total">{{ euros(f.total) }}</td>
                </tr>
              }
            </tbody>
          </table>
        </div>
        <h-paginador [pagina]="p.pagina" [paginas]="p.paginas" (paginaChange)="filtrar({ pagina: $event || null })" />
      } @else if (elegido() || buscado()) {
        <div class="vacio">
          <h2>No hay facturas así</h2>
          <p>Prueba con otro estado o con otro texto.</p>
          <button type="button" class="boton" (click)="filtrar({ estado: null, cobro: null, texto: null })">Ver todas</button>
        </div>
      } @else {
        <div class="vacio">
          <h2>Todavía no hay facturas</h2>
          <p>Cuando crees la primera, aparecerá aquí como borrador hasta que la emitas.</p>
          @if (sesion.escribe()) { <a class="boton principal" routerLink="nueva">Nueva factura</a> }
        </div>
      }
    }
  `,
  styles: `
    .filtros { justify-content: space-between; align-items: end; }
    .buscar { flex: 0 1 19rem; }
    .total { font-weight: 600; }
    .solo-movil .etiqueta { margin-top: 0.3rem; }
    @media (max-width: 40rem) { .buscar { flex: 1 1 100%; } }
  `,
})
export class Facturas {
  protected readonly sesion = inject(Sesion);
  private readonly api = inject(Api);
  private readonly router = inject(Router);

  // Los filtros viven en la dirección: al volver de una factura siguen puestos.
  readonly estado = input('', { transform: texto });
  readonly cobro = input('', { transform: texto });
  readonly buscado = input('', { transform: texto, alias: 'texto' });
  readonly pagina = input('', { transform: texto });

  protected readonly filtros = FILTROS;
  protected readonly elegido = computed(() => (this.cobro() ? `cobro:${this.cobro()}` : this.estado()));
  protected readonly nombreCobro = NOMBRE_COBRO;
  protected readonly nombreEstado = NOMBRE_ESTADO;
  protected readonly nombreFactura = NOMBRE_FACTURA;
  protected readonly euros = euros;
  protected readonly fecha = fecha;
  protected readonly lista = leer<Pagina<FacturaResumen>>(() => {
    const consulta = new URLSearchParams({ texto: this.buscado().trim(), page: this.pagina() || '0', size: '20' });
    if (this.estado()) consulta.set('estado', this.estado());
    if (this.cobro()) consulta.set('cobro', this.cobro());
    return this.api.ruta(`/facturas?${consulta}`);
  });
  private espera = 0;

  protected buscar(valor: string): void {
    clearTimeout(this.espera);
    this.espera = setTimeout(() => this.filtrar({ texto: valor || null }), 250) as unknown as number;
  }

  protected elegir(valor: string): void {
    const cobro = valor.startsWith('cobro:') ? valor.slice(6) : null;
    this.filtrar({ cobro, estado: cobro ? null : valor || null });
  }

  protected filtrar(cambios: Record<string, string | number | null>): void {
    clearTimeout(this.espera);
    if (!this.router.url.split('?')[0].endsWith('/facturas')) return;
    void this.router.navigate([], { queryParams: { pagina: null, ...cambios }, queryParamsHandling: 'merge', replaceUrl: true });
  }
}
