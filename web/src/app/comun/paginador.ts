import { Component, input, model } from '@angular/core';

@Component({
  selector: 'h-paginador',
  template: `
    @if (paginas() > 1) {
      <nav aria-label="Páginas">
        <button type="button" class="boton" [disabled]="pagina() === 0" (click)="pagina.set(pagina() - 1)">Anterior</button>
        <span class="suave">Página {{ pagina() + 1 }} de {{ paginas() }}</span>
        <button type="button" class="boton" [disabled]="pagina() + 1 >= paginas()" (click)="pagina.set(pagina() + 1)">Siguiente</button>
      </nav>
    }
  `,
  styles: `nav { display: flex; align-items: center; justify-content: space-between; gap: var(--e4); margin-top: var(--e4); }`,
})
export class Paginador {
  readonly pagina = model.required<number>();
  readonly paginas = input.required<number>();
}
