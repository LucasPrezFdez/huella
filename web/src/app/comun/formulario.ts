import { ElementRef, Signal, inject, signal } from '@angular/core';
import { Avisos } from './avisos';
import { Errores, erroresDe, mensajeDe } from './api';

export interface Formulario {
  errores: Signal<Errores>;
  enviando: Signal<boolean>;
  /** Marca los campos y lleva el foco al primero. */
  marcar(errores: Errores): void;
  /** Hace el trabajo una sola vez. Si el servidor lo rechaza, marca los campos o enseña el aviso. */
  enviar(trabajo: () => Promise<void>): Promise<void>;
}

export function formulario(): Formulario {
  const avisos = inject(Avisos);
  const elemento = inject<ElementRef<HTMLElement>>(ElementRef).nativeElement;
  const errores = signal<Errores>({});
  const enviando = signal(false);

  function marcar(nuevos: Errores): void {
    errores.set(nuevos);
    setTimeout(() => elemento.querySelector<HTMLElement>('[aria-invalid]')?.focus());
  }

  async function enviar(trabajo: () => Promise<void>): Promise<void> {
    if (enviando()) return;
    enviando.set(true);
    errores.set({});
    try {
      await trabajo();
    } catch (error) {
      const deCampos = erroresDe(error);
      if (Object.keys(deCampos).length) marcar(deCampos);
      else avisos.mal(mensajeDe(error));
    } finally {
      enviando.set(false);
    }
  }

  return { errores, enviando, marcar, enviar };
}
