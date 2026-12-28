import { Component, ElementRef, inject, signal, viewChild } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { Avisos } from '../comun/avisos';
import { mensajeDe } from '../comun/api';
import { Sesion } from '../comun/sesion';
import { NOMBRE_ROL } from '../comun/tipos';

const MENU = [
  { ruta: 'inicio', texto: 'Inicio' },
  { ruta: 'facturas', texto: 'Facturas' },
  { ruta: 'clientes', texto: 'Clientes' },
  { ruta: 'productos', texto: 'Productos' },
  { ruta: 'libro', texto: 'Libro de facturas' },
  { ruta: 'registros', texto: 'Registros' },
  { ruta: 'auditoria', texto: 'Auditoría' },
  { ruta: 'ajustes', texto: 'Ajustes' },
];

@Component({
  selector: 'h-marco',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <a class="saltar" href="#contenido" (click)="$event.preventDefault(); enfocar()">Saltar al contenido</a>
    <header [class.abierto]="abierto()">
      <div class="arriba">
        <a class="logo" routerLink="/"><img src="favicon.svg" alt="" width="32" height="32" />huella</a>
        <button type="button" class="menu" [attr.aria-expanded]="abierto()" aria-controls="lateral" (click)="abierto.set(!abierto())">
          {{ abierto() ? 'Cerrar' : 'Menú' }}
        </button>
      </div>
      @if (sesion.empresa(); as empresa) {
        <section class="empresa" aria-label="Empresa activa">
          <p class="razon">{{ empresa.razonSocial }}</p>
          <p class="chico">NIF {{ empresa.nif }} · {{ nombreRol[empresa.rol] }}</p>
        </section>
      }
      <div id="lateral" class="plegable">
        @if (sesion.datos(); as datos) {
          @if (datos.empresas.length > 1) {
            <label for="cambiar-empresa" class="chico">Cambiar de empresa</label>
            <select id="cambiar-empresa" (change)="cambiarEmpresa($any($event.target))">
              @for (e of datos.empresas; track e.id) {
                <option [value]="e.id" [selected]="e.id === sesion.empresaId()">{{ e.razonSocial }}</option>
              }
            </select>
          }
          @if (datos.variasEmpresas) {
            <p class="chico aviso">Esta instalación lleva la facturación de varias empresas.</p>
          }
        }
        <nav aria-label="Principal">
          <ul>
            @for (m of menu; track m.ruta) {
              <li><a [routerLink]="['/e', sesion.empresaId(), m.ruta]" routerLinkActive="activo" ariaCurrentWhenActive="page" (click)="abierto.set(false)">{{ m.texto }}</a></li>
            }
          </ul>
        </nav>
        <div class="abajo chico">
          <p>{{ sesion.datos()?.nombre }}</p>
          <p><a [routerLink]="['/e', sesion.empresaId(), 'cuenta']">Mi cuenta</a></p>
          <p><a routerLink="/acerca">Acerca de huella</a></p>
          <button type="button" (click)="salir()">Salir</button>
        </div>
      </div>
    </header>
    <div class="cuerpo">
      <main id="contenido" #contenido tabindex="-1"><router-outlet /></main>
      <footer class="chico suave">Demostración. huella no envía registros a la AEAT y no sirve para facturar.</footer>
    </div>
  `,
  styles: `
    :host { display: grid; grid-template-columns: minmax(0, 1fr); grid-template-rows: auto 1fr; min-height: 100dvh; }
    header { padding: 0.75rem 1rem; background: var(--lateral); color: var(--lateral-tinta); }
    header a { color: inherit; }
    header :focus-visible { outline-color: #fff; }
    .saltar { position: absolute; z-index: 20; left: 1rem; top: -5rem; padding: 0.6rem 1rem; background: var(--papel); border-radius: var(--radio); }
    .saltar:focus { top: 1rem; }
    .arriba { display: flex; justify-content: space-between; align-items: center; }
    .logo { display: flex; align-items: center; gap: 0.6rem; font-size: 1.25rem; font-weight: 700; letter-spacing: -0.02em; text-decoration: none; }
    .logo img { border-radius: 7px; border: 1px solid rgb(255 255 255 / 25%); }
    header button { padding: 0.35rem 0.8rem; border: 1px solid rgb(255 255 255 / 45%); border-radius: var(--radio); background: none; color: inherit; cursor: pointer; }
    header button:hover { background: var(--lateral-activo); }
    .empresa { margin-top: 0.6rem; overflow-wrap: anywhere; }
    .razon { font-weight: 650; line-height: 1.25; color: #fff; }
    .plegable { display: none; }
    .abierto .plegable { display: block; }
    label { display: block; margin: 0.9rem 0 0.25rem; }
    select { width: 100%; min-height: 2.4rem; padding: 0.3rem 0.5rem; border: 1px solid rgb(255 255 255 / 45%); border-radius: var(--radio); background: var(--lateral-activo); color: #fff; }
    .aviso { margin-top: 0.6rem; }
    nav { margin: 1.25rem -0.5rem; }
    nav a { display: block; padding: 0.5rem 0.75rem; border-radius: var(--radio); text-decoration: none; font-weight: 500; }
    nav a:hover { background: var(--lateral-activo); }
    nav a.activo { background: var(--lateral-activo); color: #fff; font-weight: 650; }
    .abajo { display: grid; gap: 0.5rem; justify-items: start; padding-top: 1rem; border-top: 1px solid rgb(255 255 255 / 20%); }
    .cuerpo { display: grid; grid-template-rows: 1fr auto; min-width: 0; padding: 1.5rem 1rem; }
    main { width: 100%; max-width: 74rem; min-width: 0; }
    footer { margin-top: 2.5rem; }
    @media (min-width: 60rem) {
      :host { grid-template: 1fr / 15.5rem minmax(0, 1fr); background: linear-gradient(90deg, var(--lateral) 15.5rem, transparent 0); }
      header { position: sticky; top: 0; display: flex; flex-direction: column; height: 100dvh; padding: 1.25rem; overflow-y: auto; }
      .menu { display: none; }
      .empresa { margin-top: 1.5rem; }
      .plegable, .abierto .plegable { display: flex; flex-direction: column; flex: 1; }
      .abajo { margin-top: auto; }
      .cuerpo { padding: 2rem 2.5rem 1.25rem; }
    }
  `,
})
export class Marco {
  protected readonly sesion = inject(Sesion);
  private readonly router = inject(Router);
  private readonly avisos = inject(Avisos);
  private readonly contenido = viewChild.required<ElementRef<HTMLElement>>('contenido');

  protected readonly menu = MENU;
  protected readonly nombreRol = NOMBRE_ROL;
  protected readonly abierto = signal(false);

  constructor() {
    // Al cambiar de pantalla, el foco va al contenido: si no, quien usa el teclado se queda en el menú.
    let anterior = this.router.url.split('?')[0];
    this.router.events.pipe(takeUntilDestroyed()).subscribe((evento) => {
      if (!(evento instanceof NavigationEnd)) return;
      const ruta = evento.urlAfterRedirects.split('?')[0];
      if (ruta !== anterior) {
        this.abierto.set(false);
        this.enfocar();
      }
      anterior = ruta;
    });
  }

  protected enfocar(): void {
    this.contenido().nativeElement.focus({ preventScroll: true });
  }

  protected async cambiarEmpresa(selector: HTMLSelectElement): Promise<void> {
    const cambiada = await this.router.navigate(['/e', selector.value, 'inicio']);
    // Si había cambios sin guardar y la persona se queda, el selector vuelve a decir la verdad.
    if (!cambiada) selector.value = this.sesion.empresaId();
  }

  protected async salir(): Promise<void> {
    try {
      if (!(await this.router.navigate(['/acerca'], { skipLocationChange: true }))) return;
      await this.sesion.salir();
      await this.router.navigateByUrl('/entrar');
    } catch (error) {
      this.avisos.mal(mensajeDe(error));
    }
  }
}
