import { Component, ElementRef, computed, inject, input, linkedSignal, model, output, signal, viewChild } from '@angular/core';
import { Api } from '../comun/api';
import { leer } from '../comun/leer';
import { Cliente, Pagina } from '../comun/tipos';

/** Lo que hace falta saber de un cliente para ponerlo en una factura. */
export interface ClienteElegido { id: string; nombre: string; nif: string; direccion: string }

export const elegidoDe = (c: Cliente): ClienteElegido => ({ id: c.id, nombre: c.nombre, nif: c.nif, direccion: `${c.domicilio}, ${c.codigoPostal} ${c.municipio}` });

let siguiente = 0;

/** Busca un cliente mientras se escribe. Con teclado: flechas para moverse, Intro para elegir y Escape para cerrar. */
@Component({
  selector: 'h-elegir-cliente',
  template: `
    <label [for]="id">Cliente</label>
    <input #campo [id]="id" type="text" role="combobox" autocomplete="off" aria-autocomplete="list" [value]="texto()" [disabled]="bloqueado()"
      [placeholder]="crear() ? 'Nombre o NIF' : 'Todos'" [attr.aria-expanded]="abierto()" [attr.aria-controls]="id + '-lista'"
      [attr.aria-activedescendant]="abierto() && activa() >= 0 ? id + '-' + activa() : null" [attr.aria-invalid]="error() ? true : null"
      [attr.aria-describedby]="error() ? id + '-error' : elegido() ? id + '-nif' : null"
      (input)="escribir($any($event.target).value)" (focus)="campo.select()" (click)="abierto.set(true)" (keydown)="tecla($event)" (blur)="salir()" />
    <ul [id]="id + '-lista'" role="listbox" aria-label="Clientes" [hidden]="!abierto()" (mousedown)="$event.preventDefault()">
      @for (c of encontrados(); track c.id; let i = $index) {
        <li [id]="id + '-' + i" role="option" [attr.aria-selected]="i === activa()" (click)="elegir(c)" (mouseenter)="activa.set(i)">
          <span>{{ c.nombre }}</span><span class="chico suave"><span class="solo-lector">, NIF </span>{{ c.nif }}</span>
        </li>
      }
      @if (crear()) {
        <li [id]="id + '-' + encontrados().length" class="crear" role="option" [attr.aria-selected]="encontrados().length === activa()"
          (click)="pedirNuevo()" (mouseenter)="activa.set(encontrados().length)">{{ buscado() ? 'Crear «' + buscado() + '»' : 'Crear un cliente' }}</li>
      } @else if (!encontrados().length) {
        <li role="option" aria-disabled="true" aria-selected="false" class="suave">Ningún cliente coincide</li>
      }
    </ul>
    @if (error()) { <small class="error" [id]="id + '-error'">{{ error() }}</small> }
    @else if (elegido() && crear()) { <small [id]="id + '-nif'">NIF {{ elegido()?.nif }}</small> }
  `,
  host: { class: 'campo' },
  styles: `
    :host { position: relative; }
    ul { position: absolute; z-index: 4; top: calc(1.25rem + var(--e1) + var(--alto) + var(--e1)); left: 0; width: max(100%, 18rem); max-width: calc(100vw - 2rem); max-height: 20rem; overflow-y: auto; padding: var(--e1); border: 1px solid var(--control); border-radius: var(--radio); background: var(--superficie); box-shadow: var(--sombra); }
    li { display: flex; flex-wrap: wrap; justify-content: space-between; align-items: center; gap: 0 var(--e4); min-height: var(--alto); padding: var(--e1) var(--e2); border-radius: 4px; overflow-wrap: anywhere; cursor: pointer; }
    li[aria-selected='true'] { background: var(--seleccion); }
    li[aria-disabled] { cursor: default; }
    .crear { color: var(--accion); font-weight: 500; }
    li + .crear { margin-top: var(--e1); }
  `,
})
export class ElegirCliente {
  private readonly api = inject(Api);
  private readonly campo = viewChild.required<ElementRef<HTMLInputElement>>('campo');
  protected readonly id = `cliente-${++siguiente}`;

  readonly elegido = model<ClienteElegido | null>(null);
  readonly error = input<string>();
  readonly bloqueado = input(false);
  /** Ofrece crear el cliente que no está. Sin esto, solo sirve para filtrar. */
  readonly crear = input(false);
  readonly nuevo = output<string>();

  readonly texto = linkedSignal(() => this.elegido()?.nombre ?? '');
  protected readonly abierto = signal(false);
  /** Con un cliente ya elegido se enseñan todos: abrir la lista es para cambiarlo. */
  protected readonly buscado = computed(() => (this.elegido() ? '' : this.texto().trim()));
  private readonly lista = leer<Pagina<Cliente>>(() =>
    this.abierto() ? this.api.ruta(`/clientes?${new URLSearchParams({ texto: this.buscado(), size: '8' })}`) : undefined,
  );
  protected readonly encontrados = computed(() => this.lista.datos()?.elementos ?? []);
  protected readonly activa = linkedSignal<readonly [Cliente[], string], number>({ source: () => [this.encontrados(), this.buscado()], computation: ([, buscado]) => (buscado ? 0 : -1) });

  protected escribir(texto: string): void {
    if (this.elegido()) this.elegido.set(null);
    this.texto.set(texto);
    this.abierto.set(true);
  }

  protected tecla(evento: KeyboardEvent): void {
    const opciones = this.encontrados().length + (this.crear() ? 1 : 0);
    if (evento.key === 'ArrowDown' || evento.key === 'ArrowUp') {
      evento.preventDefault();
      if (!this.abierto()) return this.abierto.set(true);
      if (opciones) this.activa.update((i) => (evento.key === 'ArrowDown' ? (i + 1) % opciones : (Math.max(i, 0) - 1 + opciones) % opciones));
    } else if (evento.key === 'Enter' && this.abierto()) {
      evento.preventDefault();
      const cliente = this.encontrados()[this.activa()];
      if (cliente) this.elegir(cliente);
      else if (this.crear() && this.activa() === this.encontrados().length) this.pedirNuevo();
    } else if (evento.key === 'Escape' && this.abierto()) {
      evento.preventDefault();
      evento.stopPropagation();
      this.abierto.set(false);
    }
  }

  protected elegir(cliente: Cliente): void {
    this.elegido.set(elegidoDe(cliente));
    this.texto.set(cliente.nombre);
    this.abierto.set(false);
  }

  protected pedirNuevo(): void {
    this.abierto.set(false);
    this.nuevo.emit(this.buscado());
  }

  protected salir(): void {
    this.abierto.set(false);
    // Al filtrar, un nombre a medias no filtra nada: se borra para no engañar.
    if (!this.crear() && !this.elegido()) {
      this.texto.set('');
      this.campo().nativeElement.value = '';
    }
  }
}
