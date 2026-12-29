import { Component, inject } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Sesion } from '../comun/sesion';

const ESTILOS = `
  main { display: grid; align-content: center; justify-items: start; gap: var(--e2); min-height: 100dvh; padding: var(--e8) max(var(--e4), (100% - 42rem) / 2); }
  .marca { margin-bottom: var(--e6); font: 600 var(--letra-20); }
  p:not(.marca) { max-width: 60ch; margin-bottom: var(--e4); color: var(--texto-2); font: var(--letra-16); }
`;

@Component({
  selector: 'h-no-encontrada',
  imports: [RouterLink],
  template: `
    <main>
      <p class="marca">huella</p>
      <h1>Esta página no existe</h1>
      <p>Puede que la dirección esté mal escrita o que la página haya cambiado de sitio.</p>
      <a class="boton" routerLink="/">Ir al inicio</a>
    </main>
  `,
  styles: ESTILOS,
})
export class NoEncontrada {}

@Component({
  selector: 'h-sin-empresas',
  template: `
    <main>
      <p class="marca">huella</p>
      <h1>Aún no tienes acceso a ninguna empresa</h1>
      <p>Pide a quien administre la tuya que te lo dé con el correo con el que has entrado.</p>
      <button type="button" class="boton" (click)="salir()">Salir</button>
    </main>
  `,
  styles: ESTILOS,
})
export class SinEmpresas {
  private readonly sesion = inject(Sesion);
  private readonly router = inject(Router);

  protected async salir(): Promise<void> {
    await this.sesion.salir();
    await this.router.navigateByUrl('/entrar');
  }
}
