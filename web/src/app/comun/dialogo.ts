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
    dialog { width: min(35rem, calc(100vw - 2rem)); max-height: calc(100dvh - 2rem); padding: clamp(1.25rem, 4vw, 2rem); border: 0; border-top: 8px solid var(--calco); background: var(--fondo); color: var(--tinta); box-shadow: var(--sombra); }
    dialog[open] { animation: subir 0.16s ease-out; }
    dialog::backdrop { background: rgb(10 14 36 / 62%); }
    @keyframes subir { from { opacity: 0; translate: 0 0.75rem; } }
    h2 { font-size: 1.5rem; line-height: 1.15; font-stretch: 116%; font-weight: 700; letter-spacing: -0.015em; margin-bottom: 1.25rem; overflow-wrap: anywhere; }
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
