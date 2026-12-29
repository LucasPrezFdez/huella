import { Component, computed, inject, input, signal, viewChild } from '@angular/core';
import { Api } from '../comun/api';
import { Avisos } from '../comun/avisos';
import { Campo } from '../comun/campo';
import { Dialogo } from '../comun/dialogo';
import { aDecimal, aTexto, euros, fecha, hoy } from '../comun/formato';
import { formulario } from '../comun/formulario';
import { Espera, leer } from '../comun/leer';
import { Sesion } from '../comun/sesion';
import { Cobro, CobrosDeFactura, NOMBRE_COBRO, NOMBRE_MEDIO } from '../comun/tipos';

/** Lo cobrado de una factura y lo que falta, con el botón para anotarlo. */
@Component({
  selector: 'h-cobros-de-factura',
  imports: [Campo, Dialogo, Espera],
  template: `
    <section class="copia picado {{ cobros.datos()?.estado }}" aria-labelledby="cobros">
      <h2 id="cobros">Cobro</h2>
      <h-espera [de]="cobros" />
      @if (cobros.datos(); as c) {
        @if (c.estado) {
          <p><span class="etiqueta {{ c.estado }}">{{ nombreCobro[c.estado] }}</span></p>
          <dl>
            <dt>{{ devolver() ? 'Por devolver' : 'Pendiente' }}</dt><dd class="num pendiente">{{ euros(positivo(c.pendiente!)) }}</dd>
            @if (c.vencimiento) { <dt>Vence</dt><dd class="num">{{ fecha(c.vencimiento) }}</dd> }
          </dl>
          @if (c.cobros.length) {
            <ul>
              @for (x of c.cobros; track x.id) {
                <li>
                  <div><strong class="num">{{ euros(x.importe) }}</strong><p class="suave chico">{{ fecha(x.fecha) }} · {{ nombreMedio[x.medio] }}</p></div>
                  @if (sesion.escribe()) {
                    <button type="button" class="boton discreto" (click)="elegido.set(x); quitada.abrir()">Quitar<span class="solo-lector"> el de {{ euros(x.importe) }}</span></button>
                  }
                </li>
              }
            </ul>
          }
          @if (sesion.escribe() && c.estado !== 'COBRADA' && c.estado !== 'SALDADA') {
            <button type="button" class="boton principal" (click)="abrir()">{{ devolver() ? 'Anotar devolución' : 'Anotar cobro' }}</button>
          }
        }
      }
    </section>
    <h-dialogo #ventana [fallo]="form.fallo()" (cerrado)="form.marcar({})" [titulo]="devolver() ? 'Anotar devolución' : 'Anotar cobro'">
      <form class="pila" novalidate (submit)="$event.preventDefault(); anotar()">
        <div class="rejilla">
          <h-campo etiqueta="Importe" [decimal]="true" [ayuda]="devolver() ? 'Lo que le devuelves.' : 'Cámbialo si te paga solo una parte.'" [(valor)]="importe" [error]="form.errores()['importe']" />
          <h-campo etiqueta="Fecha" tipo="date" [hasta]="hoy()" [(valor)]="dia" [error]="form.errores()['fecha']" />
        </div>
        <h-campo etiqueta="Cómo" [opciones]="medios" [(valor)]="medio" [error]="form.errores()['medio']" />
        <div class="botones">
          <button class="boton principal" [disabled]="form.enviando()">Guardar</button>
          <button type="button" class="boton" (click)="ventana.cerrar()">Volver</button>
        </div>
      </form>
    </h-dialogo>
    <h-dialogo #quitada [fallo]="form.fallo()" (cerrado)="form.marcar({})" titulo="¿Quitar este apunte?">
      @if (elegido(); as x) { <p>{{ euros(x.importe) }} del {{ fecha(x.fecha) }}. Quítalo si lo anotaste mal: la factura no cambia.</p> }
      <div class="botones">
        <button type="button" class="boton peligro" [disabled]="form.enviando()" (click)="quitar()">Quitar apunte</button>
        <button type="button" class="boton" (click)="quitada.cerrar()">Volver</button>
      </div>
    </h-dialogo>
  `,
  styles: `
    :host { display: flex; flex-direction: column; }
    section { display: grid; flex: 1; }
    section { align-content: start; }
    h2 { margin-bottom: 0.875rem; }
    dl { display: flex; justify-content: space-between; flex-wrap: wrap; align-items: baseline; margin: 0.75rem 0 1rem; }
    dt { flex: 1 0 40%; }
    dd { flex: 1 0 40%; text-align: right; }
    .pendiente { font-size: 1.5rem; line-height: 1.3; font-weight: 700; font-stretch: 108%; }
    ul + .boton { margin-top: 0.75rem; }
    dl:last-child { margin-bottom: 0; }
    li { display: flex; justify-content: space-between; align-items: center; gap: 0.5rem; padding: 0.5rem 0; border-top: 1px solid var(--borde); }
    section .suave { color: inherit; }
    section > .boton { width: 100%; }
    h-dialogo .botones { margin-top: 1rem; }
  `,
})
export class CobrosFactura {
  protected readonly sesion = inject(Sesion);
  private readonly api = inject(Api);
  private readonly avisos = inject(Avisos);
  protected readonly form = formulario();

  readonly facturaId = input.required<string>();
  protected readonly cobros = leer<CobrosDeFactura>(() => this.api.ruta(`/facturas/${this.facturaId()}/cobros`));
  protected readonly devolver = computed(() => this.cobros.datos()?.estado === 'A_DEVOLVER');

  protected readonly importe = signal('');
  protected readonly dia = signal('');
  protected readonly medio = signal('TRANSFERENCIA');
  protected readonly elegido = signal<Cobro | null>(null);
  protected readonly medios = Object.entries(NOMBRE_MEDIO).map(([valor, texto]) => ({ valor, texto }));

  protected readonly nombreCobro = NOMBRE_COBRO;
  protected readonly nombreMedio = NOMBRE_MEDIO;
  protected readonly euros = euros;
  protected readonly fecha = fecha;
  protected readonly hoy = hoy;
  protected readonly positivo = (importe: string) => importe.replace('-', '');

  private readonly ventana = viewChild.required<Dialogo>('ventana');
  private readonly quitada = viewChild.required<Dialogo>('quitada');

  protected abrir(): void {
    this.importe.set(aTexto(this.positivo(this.cobros.datos()?.pendiente ?? '')));
    this.dia.set(hoy());
    this.ventana().abrir();
  }

  protected anotar(): Promise<void> | void {
    const importe = aDecimal(this.importe());
    if (importe === null) return this.form.marcar({ importe: this.importe().trim() ? 'No es un número' : 'Escribe el importe' });
    // Una devolución se guarda en negativo, pero quien la anota escribe lo que devuelve.
    const conSigno = !this.devolver() ? importe : importe.startsWith('-') ? importe.slice(1) : `-${importe}`;
    return this.form.enviar(async () => {
      await this.api.crear(`/facturas/${this.facturaId()}/cobros`, { fecha: this.dia() || null, importe: conSigno, medio: this.medio() });
      const texto = this.devolver() ? 'Devolución anotada' : 'Cobro anotado';
      this.ventana().cerrar();
      this.cobros.repetir();
      this.avisos.bien(texto);
    });
  }

  protected quitar(): Promise<void> {
    return this.form.enviar(async () => {
      await this.api.quitar(`/facturas/${this.facturaId()}/cobros/${this.elegido()?.id}`);
      this.quitada().cerrar();
      this.cobros.repetir();
      this.avisos.bien('Apunte quitado');
    });
  }
}
