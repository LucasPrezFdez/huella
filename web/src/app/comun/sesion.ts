import { HttpClient, HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { Service, computed, inject, signal } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, firstValueFrom, throwError } from 'rxjs';
import { DatosSesion } from './tipos';

@Service()
export class Sesion {
  private readonly http = inject(HttpClient);

  readonly datos = signal<DatosSesion | null>(null);
  readonly empresaId = signal('');
  readonly empresa = computed(() => this.datos()?.empresas.find((e) => e.id === this.empresaId()) ?? null);
  /** El servidor comprueba el rol en cada petición. Esto solo decide qué botones se enseñan. */
  readonly escribe = computed(() => this.empresa()?.rol === 'ADMINISTRADOR' || this.empresa()?.rol === 'FACTURACION');
  readonly administra = computed(() => this.empresa()?.rol === 'ADMINISTRADOR');

  async cargar(): Promise<DatosSesion> {
    const datos = await firstValueFrom(this.http.get<DatosSesion>('/api/sesion'));
    this.datos.set(datos);
    return datos;
  }

  async entrar(correo: string, clave: string): Promise<DatosSesion> {
    // La primera lectura deja la cookie con el token CSRF que necesita la escritura.
    await this.cargar().catch(() => null);
    // Como texto: a un URLSearchParams, HttpClient le pone la cabecera de JSON.
    const formulario = new URLSearchParams({ correo, clave }).toString();
    await firstValueFrom(this.http.post('/api/sesion', formulario, { headers: { 'Content-Type': 'application/x-www-form-urlencoded' } }));
    return this.cargar();
  }

  cambiarClave(actual: string, nueva: string): Promise<unknown> {
    return firstValueFrom(this.http.put('/api/sesion/clave', { actual, nueva }));
  }

  /** Da de alta la empresa y vuelve a leer la sesión, que ya la incluye. */
  async crearEmpresa(datos: Record<string, unknown>): Promise<string> {
    const { id } = await firstValueFrom(this.http.post<{ id: string }>('/api/empresas', datos));
    await this.cargar();
    return id;
  }

  /** Al salir a propósito no se deja nada escrito en el navegador: puede ser de otra persona. */
  async salir(): Promise<void> {
    await firstValueFrom(this.http.post('/api/sesion/cerrar', null));
    Object.keys(localStorage).filter((clave) => clave.startsWith('huella borrador ')).forEach((clave) => localStorage.removeItem(clave));
    this.datos.set(null);
  }
}

/** Si la sesión ha caducado, lleva a la entrada y recuerda dónde se estaba. */
export const sesionCaducada: HttpInterceptorFn = (peticion, seguir) => {
  const sesion = inject(Sesion);
  const router = inject(Router);
  return seguir(peticion).pipe(
    catchError((error: unknown) => {
      if (error instanceof HttpErrorResponse && error.status === 401 && peticion.url !== '/api/sesion') {
        sesion.datos.set(null);
        void router.navigate(['/entrar'], { queryParams: { volver: router.url } });
      }
      return throwError(() => error);
    }),
  );
};

/** Exige sesión y fija la empresa activa a partir de la ruta. */
export const conEmpresa: CanActivateFn = async (ruta, estado) => {
  const sesion = inject(Sesion);
  const router = inject(Router);
  const datos = sesion.datos() ?? (await sesion.cargar().catch(() => null));
  if (!datos) return router.createUrlTree(['/entrar'], { queryParams: { volver: estado.url } });
  const id = ruta.paramMap.get('empresaId') ?? '';
  if (!datos.empresas.some((e) => e.id === id)) return router.createUrlTree(['/']);
  sesion.empresaId.set(id);
  return true;
};

/** La raíz lleva a la primera empresa, o a entrar. */
export const alInicio: CanActivateFn = async () => {
  const sesion = inject(Sesion);
  const router = inject(Router);
  const datos = sesion.datos() ?? (await sesion.cargar().catch(() => null));
  if (!datos) return router.createUrlTree(['/entrar']);
  const primera = datos.empresas[0];
  return primera ? router.createUrlTree(['/e', primera.id, 'inicio']) : router.createUrlTree(['/sin-empresas']);
};
