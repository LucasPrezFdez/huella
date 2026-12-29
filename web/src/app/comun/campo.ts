import { Component, computed, input, model } from '@angular/core';

export interface Opcion { valor: string; texto: string }

let siguiente = 0;

/** Un campo con su etiqueta, su ayuda y el error que ha devuelto el servidor. Con `opciones` es un desplegable. */
@Component({
  selector: 'h-campo',
  template: `
    <label [for]="id" [class.solo-lector]="compacto()">{{ etiqueta() }}</label>
    @if (opciones(); as lista) {
      <select [id]="id" [required]="obligatorio()" [disabled]="bloqueado()" [attr.aria-invalid]="error() ? true : null"
        [attr.aria-describedby]="descrito()" (change)="valor.set($any($event.target).value)">
        @if (vacia() !== null) { <option value="" [selected]="valor() === ''">{{ vacia() }}</option> }
        @for (o of lista; track o.valor) { <option [value]="o.valor" [selected]="o.valor === valor()">{{ o.texto }}</option> }
      </select>
    } @else {
      <input [id]="id" [type]="tipo()" [value]="valor()" [required]="obligatorio()" [disabled]="bloqueado()" [class.derecha]="decimal()"
        [attr.inputmode]="decimal() ? 'decimal' : null" [attr.autocomplete]="autocompletar()" [attr.maxlength]="maximo()" [attr.list]="lista()"
        [attr.max]="hasta()" [attr.aria-invalid]="error() ? true : null" [attr.aria-describedby]="descrito()" (input)="valor.set($any($event.target).value)" />
    }
    @if (ayuda() && !error()) { <small [id]="id + '-ayuda'">{{ ayuda() }}</small> }
    @if (error()) { <small class="error" [id]="id + '-error'">{{ error() }}</small> }
  `,
  styles: `
    :host { position: relative; display: grid; gap: 0.3rem; align-content: start; min-width: 0; }
    label { font-size: 0.875rem; font-weight: 600; }
    input, select { width: 100%; min-height: 2.75rem; padding: 0.4rem 0.7rem; border: 1px solid var(--borde); border-radius: var(--radio); background: var(--fondo); transition: border-color 0.12s; }
    input:hover:enabled, select:hover:enabled { border-color: var(--tinta); }
    input:focus-visible, select:focus-visible { border-color: var(--calco); outline-offset: 0; }
    input:disabled, select:disabled { background: var(--hundido); color: var(--suave); border-color: var(--raya); opacity: 1; }
    [aria-invalid] { border-color: var(--error); border-width: 2px; }
    @media (min-width: 64rem) { :host(.en-fila) label { position: absolute; width: 1px; height: 1px; overflow: hidden; clip-path: inset(50%); } }
    .derecha { text-align: right; font-variant-numeric: tabular-nums; }
    small { font-size: 0.8125rem; line-height: 1.4; color: var(--suave); }
    .error { color: var(--error); font-weight: 600; }
  `,
})
export class Campo {
  readonly etiqueta = input.required<string>();
  readonly valor = model('');
  readonly error = input<string>();
  readonly ayuda = input<string>();
  readonly tipo = input<'text' | 'email' | 'password' | 'date' | 'search'>('text');
  readonly opciones = input<Opcion[]>();
  /** El texto de la opción sin elegir, o `null` si siempre hay una elegida. */
  readonly vacia = input<string | null>(null);
  readonly obligatorio = input(false);
  readonly bloqueado = input(false);
  readonly decimal = input(false);
  /** Esconde la etiqueta a la vista, no a los lectores de pantalla. */
  readonly compacto = input(false);
  readonly autocompletar = input('off');
  readonly maximo = input<number>();
  readonly hasta = input<string>();
  readonly lista = input<string>();

  protected readonly id = `campo-${++siguiente}`;
  protected readonly descrito = computed(() => (this.error() ? `${this.id}-error` : this.ayuda() ? `${this.id}-ayuda` : null));
}
