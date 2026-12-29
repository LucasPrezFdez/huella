import { Component, ElementRef, input, output, viewChild } from '@angular/core';

let siguiente = 0;

/** Ventana modal con el `<dialog>` del navegador: atrapa el foco, se cierra con Escape y devuelve el foco al salir. */
@Component({
  selector: 'h-dialogo',
  template: `
    <dialog #ventana [class.ancha]="ancha()" [attr.aria-labelledby]="id" (close)="cerrado.emit()">
      <h2 [id]="id">{{ titulo() }}</h2>
      @if (fallo()) { <p class="nota mal" role="alert">{{ fallo() }}</p> }
      <ng-content />
    </dialog>
  `,
  styles: `
    h2 { margin-bottom: var(--e4); overflow-wrap: anywhere; }
    .ancha { width: min(56rem, calc(100vw - 2rem)); }
  `,
})
export class Dialogo {
  readonly titulo = input.required<string>();
  /** Por qué no ha salido lo que se pedía en la ventana. */
  readonly fallo = input('');
  readonly ancha = input(false);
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
