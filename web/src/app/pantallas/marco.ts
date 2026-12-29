import { Component, ElementRef, inject, signal, viewChild } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { Avisos } from '../comun/avisos';
import { mensajeDe } from '../comun/api';
import { Sesion } from '../comun/sesion';
import { NOMBRE_ROL } from '../comun/tipos';

/** Lo de facturar, lo de comprobar y los ajustes: `aparte` empieza un grupo. */
const MENU = [
  { ruta: 'inicio', texto: 'Inicio' },
  { ruta: 'facturas', texto: 'Facturas' },
  { ruta: 'clientes', texto: 'Clientes' },
  { ruta: 'productos', texto: 'Productos' },
  { ruta: 'libro', texto: 'Libro de facturas', aparte: true },
  { ruta: 'registros', texto: 'Registros' },
  { ruta: 'auditoria', texto: 'Auditoría' },
  { ruta: 'ajustes', texto: 'Ajustes', aparte: true },
];

@Component({
  selector: 'h-marco',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <a class="saltar" href="#contenido" (click)="$event.preventDefault(); enfocar()">Saltar al contenido</a>
    <header [class.abierto]="abierto()">
      <div class="arriba">
        <a class="logo" routerLink="/"><svg viewBox="4 5 24 23" aria-hidden="true"><path d="M6 22.500C5 17 5.500 12.500 8 9.500a10.500 10.500 0 0 1 16-.2c2.300 2.900 2.900 7.200 2 12.700M11 25.500c-1.200-4-1.500-8-.5-10.300a6 6 0 0 1 11 .3c.6 2 .5 4.500 0 7.500M16 16.500c.6 3.500.6 6.500.1 9.500" /></svg>huella</a>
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
            <div class="cambio">
            <label for="cambiar-empresa">Cambiar de empresa</label>
            <select id="cambiar-empresa" (change)="cambiarEmpresa($any($event.target))">
              @for (e of datos.empresas; track e.id) {
                <option [value]="e.id" [selected]="e.id === sesion.empresaId()">{{ e.razonSocial }}</option>
              }
            </select>
            </div>
          }
          @if (datos.variasEmpresas) {
            <p class="aviso">Esta instalación lleva la facturación de varias empresas.</p>
          }
        }
        <nav aria-label="Principal">
          <ul>
            @for (m of menu; track m.ruta) {
              <li [class.aparte]="m.aparte"><a [routerLink]="['/e', sesion.empresaId(), m.ruta]" routerLinkActive="activo" ariaCurrentWhenActive="page" (click)="abierto.set(false)">{{ m.texto }}</a></li>
            }
          </ul>
        </nav>
        <div class="abajo chico">
          <p class="quien">{{ sesion.datos()?.nombre }}</p>
          <a [routerLink]="['/e', sesion.empresaId(), 'cuenta']">Mi cuenta</a>
          <a routerLink="/acerca">Acerca de huella</a>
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
    header { --lado: max(var(--margen), (100% - 80rem) / 2); padding: 0.75rem var(--lado); background: var(--banda); color: #fff; }
    header a, header button { color: inherit; }
    header :focus-visible { outline-color: #fff; }
    .saltar { position: absolute; z-index: 20; left: 1rem; top: -5rem; padding: 0.6rem 1rem; background: var(--fondo); border-radius: var(--radio); }
    .saltar:focus { top: 1rem; }
    .arriba { display: flex; justify-content: space-between; align-items: center; }
    .logo { display: flex; align-items: center; gap: 0.5rem; font-size: 1.5rem; line-height: 1; font-weight: 750; font-stretch: 120%; letter-spacing: -0.035em; text-decoration: none; }
    .logo:hover { color: #fff; }
    .logo svg { width: 1.625rem; fill: none; stroke: currentColor; stroke-width: 2.4; stroke-linecap: round; }
    header button { min-height: 2.5rem; padding: 0.3rem 0.9rem; border: 1px solid rgb(255 255 255 / 55%); border-radius: var(--radio); background: none; font-weight: 600; cursor: pointer; }
    header button:hover { background: rgb(255 255 255 / 14%); border-color: #fff; }
    .empresa { margin-top: 0.6rem; overflow-wrap: anywhere; line-height: 1.3; }
    .razon { font-weight: 650; }
    .empresa .chico, .aviso, .quien { color: var(--banda-suave); }
    .aviso { margin-top: 0.35rem; font-size: 0.8125rem; line-height: 1.35; }
    .plegable { display: none; }
    .abierto .plegable { display: block; padding-top: 1rem; }

    /* El texto es el control a la vista. Encima, transparente, está el selector del navegador. */
    .cambio { position: relative; width: fit-content; border: 1px solid rgb(255 255 255 / 55%); border-radius: var(--radio); }
    .cambio:hover { background: rgb(255 255 255 / 14%); border-color: #fff; }
    .cambio:has(:focus-visible) { outline: 3px solid #fff; outline-offset: 2px; }
    .cambio label { display: flex; align-items: center; gap: 0.6rem; min-height: 2.5rem; padding: 0 0.9rem; font-size: 0.9375rem; font-weight: 600; }
    .cambio label::after { content: ''; width: 0.5rem; height: 0.5rem; margin-top: -0.25rem; border: solid; border-width: 0 2px 2px 0; rotate: 45deg; }
    .cambio select { position: absolute; inset: 0; width: 100%; height: 100%; opacity: 0; cursor: pointer; }
    .cambio option { background: var(--fondo); color: var(--tinta); }

    nav { margin: 1rem 0; }
    nav a { display: flex; align-items: center; min-height: 2.75rem; padding: 0.4rem 0.75rem; text-decoration: none; font-weight: 550; }
    nav a:hover { color: #fff; background: rgb(255 255 255 / 14%); }
    nav a.activo { background: var(--fondo); color: var(--tinta); font-weight: 650; }
    nav .aparte { margin-top: 0.5rem; padding-top: 0.5rem; border-top: 1px solid rgb(255 255 255 / 30%); }
    .abajo { display: flex; flex-wrap: wrap; align-items: center; gap: 0.75rem 1.25rem; padding: 1rem 0 0.5rem; border-top: 1px solid rgb(255 255 255 / 30%); }
    .quien { flex: 1 0 100%; }
    .cuerpo { display: grid; grid-template-columns: minmax(0, 1fr); grid-template-rows: 1fr auto; padding: 1.75rem max(var(--margen), (100% - 80rem) / 2) 1.25rem; }
    main { min-width: 0; }
    footer { margin-top: 3rem; padding-top: 0.75rem; border-top: 1px solid var(--raya); }

    @media (min-width: 64rem) {
      header { display: grid; grid-template-columns: auto auto minmax(0, 1fr) auto; column-gap: 1.75rem; align-items: start; padding-block: 1.125rem 0; }
      .menu { display: none; }
      .arriba { min-height: 2.5rem; }
      .empresa { margin: 0; padding-left: 1.75rem; border-left: 1px solid rgb(255 255 255 / 35%); max-width: 24rem; }
      /* Sus partes se colocan en la misma rejilla que la marca y la empresa. */
      .plegable, .abierto .plegable { display: contents; }
      .cambio { grid-area: 1 / 3; }
      .aviso { grid-area: 1 / 3; margin-top: 0; }
    .cambio + .aviso { margin-top: 2.85rem; }
      .abajo { grid-area: 1 / 4; display: grid; grid-template-columns: repeat(3, auto); gap: 0.1rem 1.1rem; padding: 0; border: 0; }
      .quien { grid-column: 1 / 3; }
      .abajo button { grid-area: 1 / 3 / 3; }
      nav { grid-area: 2 / 1 / 3 / -1; margin: 1.125rem 0 0; }
      nav ul { display: flex; gap: 2px; margin-left: -1rem; }
      nav a { padding-inline: 1rem; border-radius: var(--radio) var(--radio) 0 0; }
      nav .aparte { margin: 0 0 0 1.25rem; padding: 0; border: 0; }
      .cuerpo { padding-top: 2.25rem; }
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
