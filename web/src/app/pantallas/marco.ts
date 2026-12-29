import { Title } from '@angular/platform-browser';
import { Component, ElementRef, computed, inject, signal, viewChild } from '@angular/core';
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
    <a class="saltar boton" href="#contenido" (click)="$event.preventDefault(); enfocar()">Saltar al contenido</a>
    <header [class.abierto]="abierto()">
      <a class="logo" routerLink="/"><svg viewBox="4 5 24 23" aria-hidden="true"><path d="M6 22.500C5 17 5.500 12.500 8 9.500a10.500 10.500 0 0 1 16-.2c2.300 2.900 2.900 7.200 2 12.700M11 25.500c-1.200-4-1.500-8-.5-10.300a6 6 0 0 1 11 .3c.6 2 .5 4.500 0 7.500M16 16.500c.6 3.500.6 6.500.1 9.500" /></svg>huella</a>
      @if (sesion.empresa(); as empresa) {
        <div class="cambio" [class.varias]="variasMias()">
          <section aria-label="Empresa activa">
            <p class="recorta razon">{{ empresa.razonSocial }}</p>
            <p class="recorta chico suave">{{ empresa.nif }} · {{ nombreRol[empresa.rol] }}</p>
          </section>
          @if (variasMias()) {
            <select aria-label="Cambiar de empresa" (change)="cambiarEmpresa($any($event.target))">
              @for (e of sesion.datos()?.empresas; track e.id) {
                <option [value]="e.id" [selected]="e.id === sesion.empresaId()">{{ e.razonSocial }}</option>
              }
            </select>
          }
        </div>
      }
      <button type="button" class="menu boton" [attr.aria-expanded]="abierto()" aria-controls="plegable" (click)="abierto.set(!abierto())">{{ abierto() ? 'Cerrar' : 'Menú' }}</button>
      <div id="plegable" class="plegable">
        <nav class="secciones" aria-label="Principal">
          @for (m of menu; track m.ruta) {
            <a [routerLink]="['/e', sesion.empresaId(), m.ruta]" routerLinkActive="activo" ariaCurrentWhenActive="page" (click)="abierto.set(false)">{{ m.texto }}</a>
          }
        </nav>
        <div class="cuenta">
          <a class="boton discreto" [routerLink]="['/e', sesion.empresaId(), 'cuenta']" [title]="sesion.datos()?.nombre ?? ''">Mi cuenta</a>
          <button type="button" class="boton discreto" (click)="salir()">Salir</button>
        </div>
      </div>
    </header>
    <main id="contenido" #contenido tabindex="-1"><router-outlet /></main>
    <footer class="chico suave">
      <p>Demostración: huella no envía registros a la AEAT y no sirve para facturar.</p>
      @if (sesion.datos()?.variasEmpresas) { <p>Esta instalación lleva la facturación de varias empresas.</p> }
      <a routerLink="/acerca">Acerca de huella</a>
    </footer>
  `,
  styles: `
    :host { --lado: max(var(--e8), (100% - 80rem) / 2); display: grid; grid-template-columns: minmax(0, 1fr); grid-template-rows: auto 1fr auto; min-height: 100dvh; }
    .saltar { position: absolute; z-index: 20; left: var(--e4); top: -5rem; }
    .saltar:focus { top: var(--e2); }
    header { display: grid; grid-template-columns: auto minmax(0, 1fr) minmax(8rem, auto); align-items: center; gap: 0 var(--e6); padding: 0 var(--lado); border-bottom: 1px solid var(--linea); }
    .logo { display: flex; align-items: center; gap: var(--e2); min-height: var(--alto); color: var(--texto); font: 600 var(--letra-20); }
    .logo:hover { color: var(--texto); text-decoration: none; }
    .logo svg { width: 1.5rem; fill: none; stroke: currentColor; stroke-width: 2.4; stroke-linecap: round; }
    .menu { display: none; }
    .plegable { grid-area: 1 / 2; display: flex; align-items: center; justify-content: space-between; gap: var(--e3); min-width: 0; }
    .secciones { gap: 1.125rem; }
    .secciones a { white-space: nowrap; }
    .cuenta { display: flex; }

    /* El nombre es el control a la vista. Encima, transparente, está el selector del navegador. */
    .cambio { position: relative; grid-area: 1 / 3; max-width: 15rem; padding: var(--e1) var(--e2); border: 1px solid transparent; border-radius: var(--radio); }
    .cambio.varias { padding-right: var(--e8); border-color: var(--linea); }
    .cambio.varias::after { content: ''; position: absolute; right: 0.875rem; top: calc(50% - 0.3rem); width: 0.4rem; height: 0.4rem; border: solid var(--texto-2); border-width: 0 1.5px 1.5px 0; rotate: 45deg; }
    .cambio.varias:hover { border-color: var(--control); background: var(--fondo); }
    .cambio:has(:focus-visible) { outline: 2px solid var(--accion); outline-offset: 2px; }
    .razon { font-weight: 500; }
    .cambio select { position: absolute; inset: 0; width: 100%; height: 100%; opacity: 0; cursor: pointer; }
    option { background: var(--superficie); color: var(--texto); }

    main { min-width: 0; padding: var(--e8) var(--lado); }
    footer { display: flex; flex-wrap: wrap; align-items: center; gap: var(--e1) var(--e6); margin: 0 var(--lado); padding: var(--e4) 0; border-top: 1px solid var(--linea); }
    footer a { display: inline-flex; align-items: center; min-height: 1.5rem; }
    @media (max-width: 48rem) { footer a { min-height: 2.75rem; } }

    @media (max-width: 78rem) {
      header { grid-template-columns: auto minmax(0, 1fr) auto; min-height: 4rem; }
      .cambio { grid-area: 1 / 2; justify-self: end; min-width: 0; max-width: min(100%, 20rem); }
      header.abierto { grid-template-rows: 4rem auto; }
      .menu { display: inline-flex; grid-area: 1 / 3; }
      .plegable { display: none; }
      .abierto .plegable { grid-area: 2 / 1 / 3 / -1; display: grid; justify-content: stretch; padding-bottom: var(--e4); animation: aparecer var(--tiempo) ease-out; }
      .secciones { display: grid; grid-template-columns: repeat(auto-fit, minmax(10rem, 1fr)); gap: 0 var(--e6); }
      .secciones a { min-height: 2.75rem; border-block: 0; border-bottom: 1px solid var(--linea); }
      .secciones a[aria-current='page'] { border-bottom: 2px solid var(--accion); }
      .cuenta { gap: var(--e2); margin-left: calc(-1 * var(--e2)); }
    }
    @media (max-width: 48rem) {
      :host { --lado: var(--e4); }
      header { gap: 0 var(--e3); }
      main { padding-block: var(--e6); }
      footer { padding-bottom: 5.5rem; }
    }
  `,
})
export class Marco {
  protected readonly sesion = inject(Sesion);
  private readonly router = inject(Router);
  private readonly avisos = inject(Avisos);
  private readonly titulo = inject(Title);
  private readonly contenido = viewChild.required<ElementRef<HTMLElement>>('contenido');

  protected readonly menu = MENU;
  protected readonly nombreRol = NOMBRE_ROL;
  protected readonly variasMias = computed(() => (this.sesion.datos()?.empresas.length ?? 0) > 1);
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
    const contenido = this.contenido().nativeElement;
    contenido.focus({ preventScroll: true });
    // Un lector de pantalla dice el nombre de lo que recibe el foco. El router cambia el título justo después de este evento.
    queueMicrotask(() => contenido.setAttribute('aria-label', this.titulo.getTitle().split(' · ')[0]));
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
