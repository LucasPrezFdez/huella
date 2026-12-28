import { Component, inject } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Sesion } from '../comun/sesion';

@Component({
  selector: 'h-no-encontrada',
  imports: [RouterLink],
  template: `
    <main class="vacio">
      <h1>Esta página no existe</h1>
      <p>Puede que la dirección esté mal escrita o que la página haya cambiado de sitio.</p>
      <a class="boton principal" routerLink="/">Ir al inicio</a>
    </main>
  `,
})
export class NoEncontrada {}

@Component({
  selector: 'h-sin-empresas',
  template: `
    <main class="vacio">
      <h1>Aún no tienes acceso a ninguna empresa</h1>
      <p>Pide a quien administre la tuya que te lo dé con el correo con el que has entrado.</p>
      <button type="button" class="boton" (click)="salir()">Salir</button>
    </main>
  `,
})
export class SinEmpresas {
  private readonly sesion = inject(Sesion);
  private readonly router = inject(Router);

  protected async salir(): Promise<void> {
    await this.sesion.salir();
    await this.router.navigateByUrl('/entrar');
  }
}
