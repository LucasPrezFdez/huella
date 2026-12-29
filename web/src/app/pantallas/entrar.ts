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
      <p class="marca">huella</p>
      <p class="lema">Cada factura deja huella.</p>
      <p class="porque">Al emitirla queda un registro enlazado con el anterior. Si alguien cambia uno, se nota.</p>
    </section>
    <main>
      <div class="caja">
        <h1>Entrar en huella</h1>
        @if (error()) { <p class="nota mal" role="alert">{{ error() }}</p> }
        <form novalidate (submit)="$event.preventDefault(); entrar(correo(), clave())">
          <h-campo etiqueta="Correo" tipo="email" autocompletar="username" [obligatorio]="true" [(valor)]="correo" />
          <h-campo etiqueta="Contraseña" tipo="password" autocompletar="current-password" [obligatorio]="true" [(valor)]="clave" />
          <button class="boton principal" [disabled]="entrando()" [attr.aria-busy]="entrando()">{{ entrando() ? 'Entrando…' : 'Entrar' }}</button>
        </form>
        @if (acerca.datos()?.conEjemplos) {
          <section aria-labelledby="demo">
            <h2 id="demo">O entra con un usuario de ejemplo</h2>
            <ul>
              @for (u of deEjemplo; track u.correo) {
                <li>
                  <button type="button" [disabled]="entrando()" (click)="entrar(u.correo, claveDeEjemplo)">
                    <strong>{{ u.rol }}</strong><span class="suave">{{ u.puede }}</span>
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
    .portada { position: relative; overflow: hidden; display: grid; align-content: end; gap: var(--e2); padding: var(--e4); border-bottom: 1px solid var(--linea); background: var(--fondo); }
    .portada h-dibujo-huella { display: none; }
    .marca { font: 600 var(--letra-20); }
    .lema { font: 600 var(--letra-24); }
    .lema, .porque { display: none; }
    main { display: grid; align-content: center; justify-items: center; padding: var(--e8) var(--e4); }
    .caja { display: grid; gap: var(--e6); width: min(100%, 24rem); }
    form { display: grid; gap: var(--e4); }
    ul { margin-top: var(--e2); border-top: 1px solid var(--texto); }
    li button { display: grid; width: 100%; min-height: 3.5rem; padding: var(--e2); align-content: center; text-align: left; border: 0; border-bottom: 1px solid var(--linea); background: none; cursor: pointer; }
    li button:hover { background: var(--seleccion); }
    li strong { color: var(--accion); font-weight: 500; }
    @media (min-width: 60rem) {
      :host { grid-template: minmax(0, 1fr) / minmax(0, 1fr) minmax(0, 1fr); }
      .portada { grid-template-rows: auto 1fr auto auto; padding: var(--e10); border: 0; border-right: 1px solid var(--linea); }
      .portada h-dibujo-huella { display: block; place-self: center; width: min(40%, 16rem); color: var(--texto); }
      .marca { order: -1; }
      .lema, .porque { display: block; }
      .porque { max-width: 44ch; color: var(--texto-2); font: var(--letra-16); }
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
