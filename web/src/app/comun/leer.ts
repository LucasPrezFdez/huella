import { HttpResourceRequest, httpResource } from '@angular/common/http';
import { Component, Signal, computed, inject, input, linkedSignal } from '@angular/core';
import { mensajeDe } from './api';
import { Sesion } from './sesion';

export interface Lectura<T> {
  datos: Signal<T | undefined>;
  error: Signal<unknown>;
  repetir(): void;
}

/**
 * Lee de la API y vuelve a leer cuando cambia la petición. Mientras llega lo nuevo conserva lo anterior, para que la
 * página no parpadee al buscar o al pasar de página. Al cambiar de empresa no conserva nada: enseñaría datos de la otra.
 */
export function leer<T>(peticion: () => string | HttpResourceRequest | undefined): Lectura<T> {
  const sesion = inject(Sesion);
  const recurso = httpResource<T>(() => {
    const p = peticion();
    return typeof p === 'string' ? { url: p } : p;
  });
  const conservado = linkedSignal<{ empresa: string; error: unknown; valor: T | undefined }, { empresa: string; valor: T | undefined }>({
    source: () => ({ empresa: sesion.empresaId(), error: recurso.error(), valor: recurso.hasValue() ? (recurso.value() as T) : undefined }),
    computation: ({ empresa, error, valor }, previo) => ({
      empresa,
      valor: valor ?? (!error && previo?.value.empresa === empresa ? previo.value.valor : undefined),
    }),
  });
  return { datos: computed(() => conservado().valor), error: recurso.error, repetir: () => void recurso.reload() };
}

/** Lo que se ve mientras una lectura no tiene datos: la espera, o el error con un botón para repetirla. */
@Component({
  selector: 'h-espera',
  template: `
    @if (de().error()) {
      <div class="papel vacio" role="alert">
        <h2>No se han podido cargar los datos</h2>
        <p>{{ mensaje() }}</p>
        <button type="button" class="boton" (click)="de().repetir()">Volver a intentarlo</button>
      </div>
    } @else if (!de().datos()) {
      <p class="suave" role="status">Cargando…</p>
    }
  `,
  styles: `
    p[role='status'] { padding: 2rem 0; animation: aparecer 0.2s 0.25s backwards; }
    @keyframes aparecer { from { opacity: 0; } }
  `,
})
export class Espera {
  readonly de = input.required<Lectura<unknown>>();
  protected readonly mensaje = computed(() => mensajeDe(this.de().error()));
}
