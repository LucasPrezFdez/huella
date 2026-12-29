import { Component, DestroyRef, computed, inject, input, output } from '@angular/core';
import { Api } from '../comun/api';
import { Avisos } from '../comun/avisos';
import { euros, fecha, plazo } from '../comun/formato';
import { formulario } from '../comun/formulario';
import { Espera, leer } from '../comun/leer';
import { Sesion } from '../comun/sesion';
import { Cobro, CobrosDeFactura, NOMBRE_COBRO, NOMBRE_MEDIO } from '../comun/tipos';
import { AnotarCobro } from './anotar-cobro';

/** Lo que falta por cobrar de una factura, lo ya cobrado y el botón para anotar más. */
@Component({
  selector: 'h-cobros-de-factura',
  imports: [AnotarCobro, Espera],
  template: `
    <section aria-labelledby="cobros">
      <h2 id="cobros" class="solo-lector">Cobro</h2>
      <h-espera [de]="cobros" />
      @if (cobros.datos(); as c) {
        @if (c.estado) {
          <div class="franja">
            <dl class="cifras dos">
              <div>
                <dt>{{ devolver() ? 'Por devolver' : 'Pendiente' }} <span class="etiqueta {{ c.estado }}">{{ nombreCobro[c.estado] }}</span></dt>
                <dd [class.mal]="c.estado === 'VENCIDA'">{{ euros(c.pendiente!.replace('-', '')) }}</dd>
              </div>
              <div><dt>Cobrado</dt><dd class="menor">{{ euros(c.cobrado!) }}</dd></div>
              <div><dt>Vencimiento</dt><dd class="menor">{{ fecha(c.vencimiento) || 'Sin plazo' }}</dd>@if (c.vencimiento && porCobrar()) { <dd class="cuando" [class.mal]="c.estado === 'VENCIDA'">{{ plazo(c.vencimiento) }}</dd> }</div>
            </dl>
            @if (sesion.escribe() && (porCobrar() || devolver())) {
              <button type="button" class="boton principal" (click)="ventana.abrir({ facturaId: facturaId(), numero: numero(), pendiente: c.pendiente! })">{{ devolver() ? 'Anotar devolución' : 'Anotar cobro' }}</button>
            }
          </div>
          @if (c.cobros.length) {
            <ul>
              @for (x of c.cobros; track x.id) {
                <li>
                  <span>{{ fecha(x.fecha) }}</span><span class="suave">{{ nombreMedio[x.medio] }}</span><strong class="importe">{{ euros(x.importe) }}</strong>
                  @if (sesion.escribe()) {
                    <button type="button" class="boton discreto" [disabled]="form.enviando()" (click)="quitar(x)">Quitar<span class="solo-lector"> el de {{ euros(x.importe) }}</span></button>
                  }
                </li>
              }
            </ul>
          }
        }
      }
    </section>
    <h-anotar-cobro #ventana (anotado)="alCambiar()" />
  `,
  styles: `
    section { margin-bottom: var(--e8); padding-block: var(--e4); border-block: 1px solid var(--linea); }
    .franja { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: var(--e4); }
    .cifras { flex: 1 1 32rem; margin: 0; }
    .etiqueta { margin-left: var(--e1); }
    .menor { line-height: 2.5rem !important; }
    .cifras .cuando { font: var(--letra-12); color: var(--texto-2); }
    .cifras .cuando.mal { color: var(--vencida); }
    ul { max-width: 34rem; margin-top: var(--e4); }
    li { display: grid; grid-template-columns: 6rem minmax(0, 1fr) auto 5rem; align-items: center; gap: var(--e3); min-height: var(--alto); border-top: 1px solid var(--linea); }
    li .boton { justify-self: end; }
    strong { font-weight: 600; }
    @media (max-width: 48rem) { .franja > .boton { width: 100%; } .cifras { flex-basis: 100%; } .cifras > :first-child { grid-column: 1 / -1; } .cifras > :nth-child(2) { padding-left: 0; border-left: 0; } .cifras > :nth-child(3) { padding-left: var(--e4); border-left: 1px solid var(--linea); } }
  `,
})
export class CobrosFactura {
  protected readonly sesion = inject(Sesion);
  private readonly api = inject(Api);
  private readonly avisos = inject(Avisos);
  private readonly vida = inject(DestroyRef);
  protected readonly form = formulario();

  readonly facturaId = input.required<string>();
  readonly numero = input.required<string>();
  readonly cambiado = output<void>();
  protected readonly cobros = leer<CobrosDeFactura>(() => this.api.ruta(`/facturas/${this.facturaId()}/cobros`));
  protected readonly devolver = computed(() => this.cobros.datos()?.estado === 'A_DEVOLVER');
  protected readonly porCobrar = computed(() => ['PENDIENTE', 'PARCIAL', 'VENCIDA'].includes(this.cobros.datos()?.estado ?? ''));

  protected readonly nombreCobro = NOMBRE_COBRO;
  protected readonly nombreMedio = NOMBRE_MEDIO;
  protected readonly euros = euros;
  protected readonly fecha = fecha;
  protected readonly plazo = plazo;

  protected alCambiar(): void {
    this.cobros.repetir();
    this.cambiado.emit();
  }

  /** Sin preguntar: se puede deshacer, y deshacerlo es volver a anotar lo mismo. */
  protected quitar(x: Cobro): Promise<void> {
    const ruta = `/facturas/${this.facturaId()}/cobros`;
    return this.form.enviar(async () => {
      await this.api.quitar(`${ruta}/${x.id}`);
      this.alCambiar();
      this.avisos.bien(`Cobro de ${euros(x.importe)} quitado`, { texto: 'Deshacer', hacer: () => void this.reponer(ruta, x) });
    });
  }

  private reponer(ruta: string, x: Cobro): Promise<void> {
    return this.form.enviar(async () => {
      await this.api.crear(ruta, { fecha: x.fecha, importe: x.importe, medio: x.medio });
      if (!this.vida.destroyed) this.alCambiar();
      this.avisos.bien('Cobro repuesto');
    });
  }
}
