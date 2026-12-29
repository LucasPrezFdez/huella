import { Component, inject, input, linkedSignal, output } from '@angular/core';
import { Api } from '../comun/api';
import { Campo } from '../comun/campo';
import { formulario } from '../comun/formulario';
import { Cliente } from '../comun/tipos';

const pareceNif = (texto: string) => /^[A-Z\d]\d{7}[A-Z\d]$/i.test(texto);

@Component({
  selector: 'h-formulario-cliente',
  imports: [Campo],
  template: `
    <form novalidate (submit)="$event.preventDefault(); guardar()">
      <h-campo etiqueta="NIF" [obligatorio]="true" [(valor)]="nif" [error]="form.errores()['nif']" />
      <h-campo etiqueta="Nombre o razón social" [obligatorio]="true" [maximo]="120" [(valor)]="nombre" [error]="form.errores()['nombre']" />
      <h-campo etiqueta="Domicilio" [obligatorio]="true" [maximo]="200" [(valor)]="domicilio" [error]="form.errores()['domicilio']" />
      <div class="dos">
        <h-campo etiqueta="Código postal" [obligatorio]="true" [maximo]="5" [(valor)]="codigoPostal" [error]="form.errores()['codigoPostal']" />
        <h-campo etiqueta="Municipio" [obligatorio]="true" [maximo]="80" [(valor)]="municipio" [error]="form.errores()['municipio']" />
      </div>
      @if (form.fallo()) { <p class="nota mal" role="alert">{{ form.fallo() }}</p> }
      <div class="botones">
        <button class="boton principal" [disabled]="form.enviando()">Guardar cliente</button>
        <button type="button" class="boton" (click)="cancelado.emit()">Volver</button>
      </div>
    </form>
  `,
  styles: `form { display: grid; gap: var(--e4); } .dos { display: grid; grid-template-columns: 1fr 2fr; gap: var(--e4); }`,
})
export class FormularioCliente {
  private readonly api = inject(Api);
  protected readonly form = formulario();

  /** El cliente que se cambia, o `null` si es nuevo. */
  readonly cliente = input<Cliente | null>(null);
  /** Lo que ya se había escrito al buscarlo: su nombre o su NIF. */
  readonly escrito = input('');
  /** Una función y no un `output`: si se cierra la ventana mientras guarda, el resultado tiene que llegar igual. */
  readonly alGuardar = input.required<(cliente: Cliente) => void>();
  readonly cancelado = output<void>();

  protected readonly nif = linkedSignal(() => this.cliente()?.nif ?? (pareceNif(this.escrito()) ? this.escrito().toUpperCase() : ''));
  protected readonly nombre = linkedSignal(() => this.cliente()?.nombre ?? (pareceNif(this.escrito()) ? '' : this.escrito()));
  protected readonly domicilio = linkedSignal(() => this.cliente()?.domicilio ?? '');
  protected readonly codigoPostal = linkedSignal(() => this.cliente()?.codigoPostal ?? '');
  protected readonly municipio = linkedSignal(() => this.cliente()?.municipio ?? '');

  protected guardar(): Promise<void> {
    return this.form.enviar(async () => {
      const datos = {
        nif: this.nif(), nombre: this.nombre(), domicilio: this.domicilio(), codigoPostal: this.codigoPostal().trim(), municipio: this.municipio(),
      };
      const anterior = this.cliente();
      const alGuardar = this.alGuardar();
      alGuardar(
        anterior ? await this.api.cambiar<Cliente>(`/clientes/${anterior.id}`, datos) : await this.api.crear<Cliente>('/clientes', datos),
      );
    });
  }
}
