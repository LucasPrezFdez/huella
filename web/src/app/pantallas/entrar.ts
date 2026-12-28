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
      <h-dibujo-huella [huella]="dibujo" [lado]="26" />
      <p class="lema">Cada factura deja huella.</p>
      <p>Al emitirla queda un registro enlazado con el anterior. Si alguien cambia uno, se nota.</p>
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
    :host { display: grid; grid-template-columns: minmax(0, 1fr); min-height: 100dvh; }
    .portada { display: none; }
    main { display: grid; place-items: center; padding: 2rem 1rem; }
    .caja { display: grid; gap: 1.5rem; width: min(100%, 25rem); }
    form { display: grid; gap: 1rem; }
    form .boton { min-height: 2.75rem; margin-top: 0.25rem; }
    ul { display: grid; gap: 0.5rem; margin-top: 0.75rem; }
    li button { display: grid; width: 100%; padding: 0.65rem 0.9rem; text-align: left; border: 1px solid var(--borde); border-radius: var(--radio); background: var(--papel); cursor: pointer; }
    li button:hover { border-color: var(--marca); background: var(--marca-suave); }
    @media (min-width: 60rem) {
      :host { grid-template-columns: minmax(0, 1.1fr) minmax(0, 1fr); }
      .portada { display: grid; align-content: center; gap: 0.75rem; padding: 3rem clamp(2rem, 6vw, 6rem); background: var(--lateral); color: var(--lateral-tinta); overflow: hidden; }
      .portada h-dibujo-huella { color: #6fcdbc; margin: 0 0 1.5rem -2rem; }
      .portada p { max-width: 34ch; font-size: 1.125rem; }
      .portada .lema { max-width: none; font-size: clamp(2rem, 3.2vw, 3rem); line-height: 1.1; font-weight: 650; letter-spacing: -0.02em; color: #fff; }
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
