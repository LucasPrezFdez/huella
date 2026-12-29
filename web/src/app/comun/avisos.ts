import { Component, Service, inject, signal } from '@angular/core';

interface Aviso { id: number; texto: string; mal: boolean }

/** Mensajes cortos después de una acción. */
@Service()
export class Avisos {
  readonly lista = signal<Aviso[]>([]);
  private siguiente = 0;

  bien(texto: string): void {
    this.poner(texto, false);
  }

  mal(texto: string): void {
    this.poner(texto, true);
  }

  quitar(id: number): void {
    this.lista.update((lista) => lista.filter((a) => a.id !== id));
  }

  private poner(texto: string, mal: boolean): void {
    const id = ++this.siguiente;
    this.lista.update((lista) => [...lista.slice(-2), { id, texto, mal }]);
    setTimeout(() => this.quitar(id), mal ? 12_000 : 6_000);
  }
}

@Component({
  selector: 'h-avisos',
  template: `
    <div role="status" aria-live="polite">
      @for (a of avisos.lista(); track a.id) {
        <p class="nota" [class.bien]="!a.mal" [class.mal]="a.mal">
          {{ a.texto }}
          <button type="button" (click)="avisos.quitar(a.id)" aria-label="Cerrar el aviso">✕</button>
        </p>
      }
    </div>
  `,
  styles: `
    div { position: fixed; z-index: 10; right: 1rem; bottom: 1rem; display: grid; gap: 0.5rem; width: min(26rem, calc(100vw - 2rem)); }
    p { display: flex; justify-content: space-between; align-items: center; gap: 1rem; border: 1px solid var(--tinta); box-shadow: var(--sombra); font-weight: 600; }
    button { min-width: 2rem; min-height: 2rem; border: 0; background: none; cursor: pointer; }
  `,
})
export class ListaDeAvisos {
  protected readonly avisos = inject(Avisos);
}
