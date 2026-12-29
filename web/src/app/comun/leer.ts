import { HttpErrorResponse, HttpResourceRequest, httpResource } from '@angular/common/http';
import { Component, Signal, computed, inject, input, linkedSignal } from '@angular/core';
import { mensajeDe } from './api';
import { Sesion } from './sesion';

export interface Lectura<T> {
  datos: Signal<T | undefined>;
  error: Signal<unknown>;
  repetir(): void;
}

/** No hay red, o ha fallado el servidor: nada que ver con lo que se ha pedido. */
const pasajero = (error: unknown) => error instanceof HttpErrorResponse && (error.status === 0 || error.status >= 500);

/**
 * Lee de la API y vuelve a leer cuando cambia la petición. Mientras llega lo nuevo conserva lo anterior, para que la
 * página no parpadee al buscar o al pasar de página. También si se cae la red: es mejor ver los últimos datos, con un
 * aviso, que ninguno. Al cambiar de empresa no conserva nada: enseñaría datos de la otra.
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
      valor: valor ?? ((!error || pasajero(error)) && previo?.value.empresa === empresa ? previo.value.valor : undefined),
    }),
  });
  return { datos: computed(() => conservado().valor), error: recurso.error, repetir: () => void recurso.reload() };
}

/** Lo que se ve mientras una lectura no tiene datos: la espera, o el error con un botón para repetirla. */
@Component({
  selector: 'h-espera',
  template: `
    @if (de().error() && de().datos()) {
      <div class="nota" role="alert">
        <p>{{ mensaje() }} Lo que ves es de la última vez que cargó.</p>
        <button type="button" class="boton" (click)="de().repetir()">Volver a intentarlo</button>
      </div>
    } @else if (de().error()) {
      <div class="vacio" role="alert">
        <h2>No se han podido cargar los datos</h2>
        <p>{{ mensaje() }}</p>
        <button type="button" class="boton" (click)="de().repetir()">Volver a intentarlo</button>
      </div>
    } @else if (!de().datos()) {
      <div class="espera" role="status">
        <span class="solo-lector">Cargando…</span>
        @for (ancho of [92, 76, 84, 68, 88]; track ancho) { <span class="hueco" [style.width.%]="ancho"></span> }
      </div>
    }
  `,
  styles: `
    .nota { margin-bottom: var(--e4); }
    .espera { display: grid; gap: var(--e6); padding: var(--e4) 0; }
  `,
})
export class Espera {
  readonly de = input.required<Lectura<unknown>>();
  protected readonly mensaje = computed(() => mensajeDe(this.de().error()));
}
