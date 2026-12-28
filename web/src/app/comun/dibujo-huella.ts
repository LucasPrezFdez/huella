import { Component, computed, input } from '@angular/core';
import { crestas } from './formato';

/** La huella dactilar de un registro, dibujada a partir de su SHA-256. El texto de la huella va siempre al lado. */
@Component({
  selector: 'h-dibujo-huella',
  template: `
    <svg viewBox="0 0 48 48" aria-hidden="true" [style.width.rem]="lado()">
      <g transform="translate(24 24) scale(0.88 1.05)">
        @for (c of arcos(); track c.radio) {
          <circle [attr.r]="c.radio" pathLength="100" [attr.stroke-dasharray]="c.trazo" [attr.transform]="'rotate(' + c.giro + ')'" />
        }
      </g>
    </svg>
  `,
  styles: `
    :host { display: inline-flex; color: var(--marca); }
    svg { height: auto; }
    circle { fill: none; stroke: currentColor; stroke-width: 1.9; }
  `,
})
export class DibujoHuella {
  readonly huella = input.required<string>();
  readonly lado = input(2.75);
  protected readonly arcos = computed(() => crestas(this.huella()));
}
