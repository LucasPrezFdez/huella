import { Component, DestroyRef, computed, inject, output, signal, viewChild } from '@angular/core';
import { Api } from '../comun/api';
import { Avisos } from '../comun/avisos';
import { Campo } from '../comun/campo';
import { Dialogo } from '../comun/dialogo';
import { aDecimal, aTexto, hoy } from '../comun/formato';
import { formulario } from '../comun/formulario';
import { Cobro, NOMBRE_MEDIO } from '../comun/tipos';

/** De qué factura es el cobro. Con `pendiente` en negativo, lo que se anota es una devolución. */
export interface PorAnotar { facturaId: string; numero: string; pendiente: string }

/** La ventana para anotar un cobro. Viene rellena con todo lo pendiente y la fecha de hoy: lo normal es solo guardar. */
@Component({
  selector: 'h-anotar-cobro',
  imports: [Campo, Dialogo],
  template: `
    <h-dialogo #ventana [fallo]="form.fallo()" (cerrado)="form.marcar({})" [titulo]="(devolver() ? 'Anotar devolución de ' : 'Anotar cobro de ') + (de()?.numero ?? '')">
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
  `,
})
export class AnotarCobro {
  private readonly api = inject(Api);
  private readonly avisos = inject(Avisos);
  protected readonly form = formulario();
  private readonly ventana = viewChild.required<Dialogo>('ventana');

  readonly anotado = output<void>();
  /** «Deshacer» puede llegar cuando ya se está en otra pantalla. */
  private readonly vida = inject(DestroyRef);
  protected readonly de = signal<PorAnotar | null>(null);
  protected readonly devolver = computed(() => !!this.de()?.pendiente.startsWith('-'));
  protected readonly importe = signal('');
  protected readonly dia = signal('');
  protected readonly medio = signal('TRANSFERENCIA');
  protected readonly medios = Object.entries(NOMBRE_MEDIO).map(([valor, texto]) => ({ valor, texto }));
  protected readonly hoy = hoy;

  abrir(de: PorAnotar): void {
    this.de.set(de);
    this.importe.set(aTexto(de.pendiente.replace('-', '')));
    this.dia.set(hoy());
    this.ventana().abrir();
  }

  protected anotar(): Promise<void> | void {
    const importe = aDecimal(this.importe());
    if (importe === null) return this.form.marcar({ importe: this.importe().trim() ? 'No es un número. Escríbelo como 121,50' : 'Escribe el importe' });
    // Una devolución se guarda en negativo, pero quien la anota escribe lo que devuelve.
    const conSigno = !this.devolver() ? importe : importe.startsWith('-') ? importe.slice(1) : `-${importe}`;
    return this.form.enviar(async () => {
      const { facturaId, numero } = this.de()!;
      const ruta = `/facturas/${facturaId}/cobros`;
      const antes = await this.api.leer<{ cobros: Cobro[] }>(ruta);
      await this.api.crear(ruta, { fecha: this.dia() || null, importe: conSigno, medio: this.medio() });
      const texto = this.devolver() ? 'Devolución anotada' : 'Cobro anotado';
      this.ventana().cerrar();
      if (!this.vida.destroyed) this.anotado.emit();
      this.avisos.bien(`${texto} en ${numero}`, { texto: 'Deshacer', hacer: () => void this.deshacer(ruta, antes.cobros) });
    });
  }

  /** La API no dice qué apunte ha creado: es el que no estaba antes. */
  private deshacer(ruta: string, antes: Cobro[]): Promise<void> {
    return this.form.enviar(async () => {
      const { cobros } = await this.api.leer<{ cobros: Cobro[] }>(ruta);
      const nuevos = cobros.filter((c) => !antes.some((a) => a.id === c.id));
      if (nuevos.length === 1) await this.api.quitar(`${ruta}/${nuevos[0].id}`);
      if (!this.vida.destroyed) this.anotado.emit();
      if (nuevos.length === 1) this.avisos.bien('Apunte quitado');
      else this.avisos.mal('Hay más cobros nuevos en esta factura. Quita el que sobre desde su página.');
    });
  }
}
