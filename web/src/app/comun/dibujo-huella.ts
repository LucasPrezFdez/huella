import { Component, computed, input } from '@angular/core';
import { crestas } from './formato';

/** La huella dactilar de un registro, dibujada a partir de su SHA-256. El texto de la huella va siempre al lado. */
@Component({
  selector: 'h-dibujo-huella',
  template: `<svg viewBox="0 0 100 124" aria-hidden="true"><path [attr.d]="trazo()" /></svg>`,
  styles: `
    :host { display: block; width: 4rem; color: var(--texto-2); }
    svg { display: block; width: 100%; height: auto; }
    path { fill: none; stroke: currentColor; stroke-width: 2.7; stroke-linecap: round; stroke-linejoin: round; }
  `,
})
export class DibujoHuella {
  readonly huella = input.required<string>();
  protected readonly trazo = computed(() => crestas(this.huella()).join(''));
}
