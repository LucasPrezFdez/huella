import { Component, inject, input, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { mensajeDe } from '../comun/api';
import { Campo } from '../comun/campo';
import { DibujoHuella } from '../comun/dibujo-huella';
import { leer } from '../comun/leer';
import { Sesion } from '../comun/sesion';
import { Acerca } from '../comun/tipos';

/** Los usuarios de `DatosDeEjemplo`. Solo se enseñan si la instalación dice que los tiene. */
const DE_EJEMPLO = [
  { correo: 'admin@ejemplo.test', rol: 'Administración', puede: 'Lo hace todo en las dos empresas' },
  { correo: 'facturacion@ejemplo.test', rol: 'Facturación', puede: 'Emite en una y consulta la otra' },
  { correo: 'consulta@ejemplo.test', rol: 'Consulta', puede: 'Ve todo y no cambia nada' },
];
const CLAVE_DE_EJEMPLO = 'prueba-huella';

@Component({
  selector: 'h-entrar',
  imports: [Campo, DibujoHuella, RouterLink],
  template: `
    <section class="portada" aria-hidden="true">
      <h-dibujo-huella [huella]="dibujo" />
      <p class="marca ancha">huella</p>
      <p class="lema ancha">Cada factura deja huella.</p>
      <p class="porque">Al emitirla queda un registro enlazado con el anterior. Si alguien cambia uno, se nota.</p>
    </section>
    <main>
      <div class="caja">
        <h1>Entrar en huella</h1>
        @if (error()) { <p class="nota mal" role="alert">{{ error() }}</p> }
        <form novalidate (submit)="$event.preventDefault(); entrar(correo(), clave())">
          <h-campo etiqueta="Correo" tipo="email" autocompletar="username" [obligatorio]="true" [(valor)]="correo" />
          <h-campo etiqueta="Contraseña" tipo="password" autocompletar="current-password" [obligatorio]="true" [(valor)]="clave" />
          <button class="boton principal" [disabled]="entrando()">{{ entrando() ? 'Entrando…' : 'Entrar' }}</button>
        </form>
        @if (acerca.datos()?.conEjemplos) {
          <section aria-labelledby="demo">
            <h2 id="demo">O entra con un usuario de ejemplo</h2>
            <ul>
              @for (u of deEjemplo; track u.correo) {
                <li>
                  <button type="button" [disabled]="entrando()" (click)="entrar(u.correo, claveDeEjemplo)">
                    <strong>{{ u.rol }}</strong><span class="suave chico">{{ u.puede }}</span>
                  </button>
                </li>
              }
            </ul>
          </section>
        }
        <p class="chico suave">huella es una demostración: no envía registros a la AEAT y no sirve para facturar. <a routerLink="/acerca">Acerca de huella</a></p>
      </div>
    </main>
  `,
  styles: `
    :host { display: grid; grid-template-columns: minmax(0, 1fr); grid-template-rows: auto 1fr; min-height: 100dvh; }
    .portada { position: relative; overflow: hidden; display: grid; align-content: end; gap: 0.5rem; min-height: 10.5rem; padding: 1.25rem var(--margen); background: var(--banda); color: #fff; }
    .portada h-dibujo-huella { position: absolute; right: -2.5rem; top: -4.5rem; width: 15rem; color: #7f90ec; rotate: 14deg; }
    .portada p { position: relative; }
    .marca { align-self: start; font-size: 1.5rem; line-height: 1; letter-spacing: -0.035em; }
    .lema { font-size: 1.75rem; line-height: 1; max-width: 7.5em; letter-spacing: -0.03em; }
    .porque { display: none; }
    main { display: grid; place-items: center; padding: 2rem var(--margen); }
    .caja { display: grid; gap: 1.75rem; width: min(100%, 25rem); }
    form { display: grid; gap: 1rem; }
    form .boton { margin-top: 0.25rem; }
    ul { margin-top: 0.75rem; border-top: 2px solid var(--tinta); }
    li button { display: grid; width: 100%; padding: 0.7rem 0.5rem; text-align: left; border: 0; border-bottom: 1px solid var(--raya); background: none; cursor: pointer; }
    li button:hover { background: var(--hundido); }
    li button:hover strong { text-decoration: underline; text-underline-offset: 0.2em; }
    li strong { color: var(--calco); font-weight: 650; }
    @media (min-width: 60rem) {
      :host { grid-template: minmax(0, 1fr) / minmax(0, 1.2fr) minmax(0, 1fr); }
      .portada { gap: 1rem; padding: 2.5rem clamp(2.5rem, 5vw, 5rem) 3.5rem; grid-template-rows: 1fr auto auto; }
      .portada h-dibujo-huella { right: -16%; top: -24%; width: min(84%, 50rem); }
      .marca { font-size: 2rem; }
      .lema { font-size: clamp(3.25rem, 6vw, 6rem); line-height: 0.94; letter-spacing: -0.045em; }
      .porque { display: block; max-width: 36ch; font-size: 1.125rem; }
    }
  `,
})
export class Entrar {
  private readonly sesion = inject(Sesion);
  private readonly router = inject(Router);

  /** Adónde ir después, si la sesión caducó a medias. */
  readonly volver = input<string>();

  protected readonly acerca = leer<Acerca>(() => '/api/acerca');
  protected readonly deEjemplo = DE_EJEMPLO;
  protected readonly claveDeEjemplo = CLAVE_DE_EJEMPLO;
  /** La huella del primer registro de ejemplo de la AEAT. */
  protected readonly dibujo = '3C464DAF61ACB827C65FDA19F352A4E3BDC2C640E9E9FC4CC058073F38F12F60';
  protected readonly correo = signal('');
  protected readonly clave = signal('');
  protected readonly error = signal('');
  protected readonly entrando = signal(false);

  protected async entrar(correo: string, clave: string): Promise<void> {
    if (!correo || !clave) {
      this.error.set('Escribe tu correo y tu contraseña.');
      return;
    }
    this.entrando.set(true);
    this.error.set('');
    try {
      await this.sesion.entrar(correo, clave);
      await this.router.navigateByUrl(this.volver() || '/');
    } catch (error) {
      this.error.set(mensajeDe(error));
      this.clave.set('');
    } finally {
      this.entrando.set(false);
    }
  }
}
