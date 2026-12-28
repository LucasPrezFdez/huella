import { Component, ElementRef, input, output, viewChild } from '@angular/core';

let siguiente = 0;

/** Ventana modal con el `<dialog>` del navegador: atrapa el foco, se cierra con Escape y devuelve el foco al salir. */
@Component({
  selector: 'h-dialogo',
  template: `
    <dialog #ventana [attr.aria-labelledby]="id" (close)="cerrado.emit()">
      <h2 [id]="id">{{ titulo() }}</h2>
      @if (fallo()) { <p class="nota mal" role="alert">{{ fallo() }}</p> }
      <ng-content />
    </dialog>
  `,
  styles: `
    dialog { width: min(34rem, calc(100vw - 2rem)); max-height: calc(100dvh - 2rem); padding: 1.5rem; border: 1px solid var(--raya); border-radius: 14px; background: var(--papel); color: var(--tinta); box-shadow: var(--sombra); }
    dialog::backdrop { background: rgb(10 20 25 / 55%); }
    h2 { font-size: 1.25rem; margin-bottom: 1rem; }
    .nota { margin-bottom: 1rem; }
  `,
})
export class Dialogo {
  readonly titulo = input.required<string>();
  /** Por qué no ha salido lo que se pedía en la ventana. */
  readonly fallo = input('');
  readonly cerrado = output<void>();
  protected readonly id = `dialogo-${++siguiente}`;
  private readonly ventana = viewChild.required<ElementRef<HTMLDialogElement>>('ventana');

  abrir(): void {
    this.ventana().nativeElement.showModal();
  }

  cerrar(): void {
    this.ventana().nativeElement.close();
  }
}
