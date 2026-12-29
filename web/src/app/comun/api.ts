import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { Sesion } from './sesion';

/** Los motivos por campo, con los mismos nombres que usa el servidor: `nif`, `lineas[0].cantidad`… */
export type Errores = Record<string, string>;

export function mensajeDe(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    if (error.status === 0) return 'No hay conexión con el servidor. Comprueba tu red y vuelve a intentarlo.';
    if (error.status < 500 && typeof error.error?.detail === 'string') return error.error.detail;
  }
  return 'Algo ha fallado en el servidor. Vuelve a intentarlo.';
}

export const erroresDe = (error: unknown): Errores => (error instanceof HttpErrorResponse && error.error?.errores) || {};

/** Las escrituras, y las lecturas sueltas que hacen falta en medio de una. Las de cada pantalla usan `leer`. */
@Service()
export class Api {
  private readonly http = inject(HttpClient);
  private readonly sesion = inject(Sesion);

  /** La ruta de la empresa activa. */
  ruta(resto = ''): string {
    return `/api/empresas/${this.sesion.empresaId()}${resto}`;
  }

  leer<T>(resto: string): Promise<T> {
    return firstValueFrom(this.http.get<T>(this.ruta(resto)));
  }

  descargar(resto: string): Promise<Blob> {
    return firstValueFrom(this.http.get(this.ruta(resto), { responseType: 'blob' }));
  }

  crear<T>(resto: string, cuerpo: unknown = null): Promise<T> {
    return firstValueFrom(this.http.post<T>(this.ruta(resto), cuerpo));
  }

  cambiar<T>(resto: string, cuerpo: unknown): Promise<T> {
    return firstValueFrom(this.http.put<T>(this.ruta(resto), cuerpo));
  }

  quitar(resto: string): Promise<void> {
    return firstValueFrom(this.http.delete<void>(this.ruta(resto)));
  }
}
