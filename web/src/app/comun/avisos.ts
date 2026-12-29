import { Component, Service, inject, signal } from '@angular/core';

/** Lo que se puede hacer desde el propio aviso, como deshacer. */
export interface Accion { texto: string; hacer: () => void }
interface Aviso { id: number; texto: string; mal: boolean; accion?: Accion }

/** Mensajes cortos después de una acción. */
@Service()
export class Avisos {
  readonly lista = signal<Aviso[]>([]);
  private siguiente = 0;

  bien(texto: string, accion?: Accion): void {
    this.poner(texto, false, accion);
  }

  mal(texto: string): void {
    this.poner(texto, true);
  }

  quitar(id: number): void {
    this.lista.update((lista) => lista.filter((a) => a.id !== id));
  }

  private poner(texto: string, mal: boolean, accion?: Accion): void {
    const id = ++this.siguiente;
    this.lista.update((lista) => [...lista.slice(-2), { id, texto, mal, accion }]);
    setTimeout(() => this.quitar(id), mal || accion ? 12_000 : 6_000);
  }
}

@Component({
  selector: 'h-avisos',
  template: `
    <div role="status" aria-live="polite">
      @for (a of avisos.lista(); track a.id) {
        <p class="flotante">
          <span>@if (a.mal) { <strong>Atención:</strong> }{{ a.texto }}</span>
          <span class="acciones">
            @if (a.accion; as accion) { <button type="button" class="boton" (click)="avisos.quitar(a.id); accion.hacer()">{{ accion.texto }}</button> }
            <button type="button" class="boton cerrar" (click)="avisos.quitar(a.id)" aria-label="Cerrar el aviso">✕</button>
          </span>
        </p>
      }
    </div>
  `,
  styles: `
    div { position: fixed; z-index: 10; right: var(--e4); bottom: var(--e4); display: grid; gap: var(--e2); }
    strong { font-weight: 600; }
    strong::after { content: ' '; }
    .acciones { display: flex; }
    .flotante .boton:hover { background: color-mix(in srgb, currentColor 16%, transparent); }
    .flotante .cerrar { min-width: var(--alto); padding: 0; text-decoration: none; }
    @media (max-width: 48rem) { div { left: var(--e4); bottom: 5rem; } .flotante { width: auto; } }
  `,
})
export class ListaDeAvisos {
  protected readonly avisos = inject(Avisos);
}
