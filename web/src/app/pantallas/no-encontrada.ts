import { Component, inject } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Sesion } from '../comun/sesion';

const ESTILOS = `
  main { display: grid; align-content: center; justify-items: start; gap: 1rem; min-height: 100dvh; padding: 2rem max(var(--margen), (100% - 46rem) / 2); background: var(--banda); color: #fff; }
  .marca { font-size: 1.5rem; line-height: 1; letter-spacing: -0.035em; }
  h1 { max-width: 16ch; font-size: clamp(2.25rem, 1.5rem + 3.5vw, 4rem); line-height: 1; }
  p:not(.marca) { max-width: 46ch; margin-bottom: 0.75rem; font-size: 1.125rem; }
  main :focus-visible { outline-color: #fff; }
`;

@Component({
  selector: 'h-no-encontrada',
  imports: [RouterLink],
  template: `
    <main>
      <p class="marca ancha">huella</p>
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
      <p class="marca ancha">huella</p>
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
