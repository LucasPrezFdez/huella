import { HttpClient } from '@angular/common/http';
import { Component, inject, linkedSignal, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { Api, mensajeDe } from '../comun/api';
import { Avisos } from '../comun/avisos';
import { DibujoHuella } from '../comun/dibujo-huella';
import { momento } from '../comun/formato';
import { Espera, leer } from '../comun/leer';
import { Paginador } from '../comun/paginador';
import { Sesion } from '../comun/sesion';
import { Pagina, Registro, Verificacion } from '../comun/tipos';

@Component({
  selector: 'h-registros',
  imports: [RouterLink, DibujoHuella, Espera, Paginador],
  template: `
    <div class="cabecera">
      <div>
        <h1>Registros</h1>
        <p>Cada factura emitida o anulada deja un registro que incluye la huella del anterior. Si se cambia o se borra uno, la cadena deja de cuadrar.</p>
      </div>
      <button type="button" class="boton principal" [disabled]="comprobando()" (click)="comprobar()">{{ comprobando() ? 'Comprobando…' : 'Comprobar la cadena' }}</button>
    </div>
    <div aria-live="polite">
      @if (resultado(); as r) {
        @if (r.correcta) {
          <p class="nota bien"><strong>La cadena está entera.</strong> Se han vuelto a calcular las huellas de {{ r.registros }} {{ r.registros === 1 ? 'registro' : 'registros' }} y todas cuadran.</p>
        } @else {
          <div class="nota mal">
            <p><strong>La cadena no cuadra.</strong> No emitas nada más hasta saber qué ha pasado.</p>
            <ul>@for (p of r.problemas; track $index) { <li>Registro {{ p.posicion }}, {{ p.numSerie }}: {{ p.motivo }}</li> }</ul>
          </div>
        }
      }
    </div>
    <h-espera [de]="lista" />
    @if (lista.datos(); as p) {
      @if (p.elementos.length) {
        <ol class="cadena" [class.entera]="resultado()?.correcta">
          @for (r of p.elementos; track r.id) {
            <li [style.--turno]="$index">
              <div class="talon picado {{ r.tipo }}"><h-dibujo-huella [huella]="r.huella" /></div>
              <article [attr.aria-label]="'Registro ' + r.posicion">
                <div class="linea">
                  <h2>{{ r.posicion }}. <a [routerLink]="['../facturas', r.facturaId]">{{ r.numSerie }}</a></h2>
                  <span class="etiqueta {{ r.tipo }}">{{ r.tipo === 'ALTA' ? 'Alta' : 'Anulación' }}</span>
                  <span class="suave chico num">{{ momento(r.generado) }}</span>
                  <a class="chico xml" [href]="api.ruta('/registros/' + r.id + '/xml')" download>XML<span class="solo-lector"> del registro {{ r.posicion }}</span></a>
                </div>
                <p class="codigo">{{ r.huella }}</p>
                <p class="suave chico">{{ r.posicion > 1 ? 'Enlaza con el registro ' + (r.posicion - 1) : 'Es el primero: aquí empieza la cadena' }}</p>
              </article>
            </li>
          }
        </ol>
        <h-paginador [(pagina)]="pagina" [paginas]="p.paginas" />
      } @else {
        <div class="vacio"><h2>Todavía no hay registros</h2><p>El primero se crea al emitir la primera factura.</p></div>
      }
    }
  `,
  styles: `
    .nota { margin-bottom: 1.5rem; }
    .nota ul { margin-top: 0.5rem; }
    /* Una tira continua: cada talón sigue unido al anterior por la línea de puntos. */
    .cadena { border-top: 2px solid var(--tinta); }
    .cadena > li { display: grid; grid-template-columns: 8rem minmax(0, 1fr); }
    .talon { display: grid; place-items: center; padding: 0.875rem; background-color: var(--copia); }
    .talon h-dibujo-huella { width: 4.25rem; }
    .talon, .talon h-dibujo-huella { transition: background-color 0.25s, color 0.25s; transition-delay: calc(var(--turno) * 40ms); }
    .entera .talon { background-color: var(--verde); }
    .entera .talon h-dibujo-huella { color: var(--tinta-verde); }
    article { display: grid; align-content: center; gap: 0.35rem; padding: 0.875rem 0 0.875rem 1.5rem; border-bottom: 1px solid var(--raya); }
    .linea { display: flex; flex-wrap: wrap; align-items: center; gap: 0.35rem 0.9rem; }
    .linea h2 a { text-decoration-color: transparent; }
    .linea h2 a:hover { text-decoration-color: currentColor; }
    .xml { margin-left: auto; font-weight: 600; }
    @media (max-width: 40rem) { .cadena > li { grid-template-columns: 4.5rem minmax(0, 1fr); } .talon { padding: 0.5rem; } .talon h-dibujo-huella { width: 3.25rem; } article { padding-left: 0.875rem; } }
  `,
})
export class Registros {
  protected readonly api = inject(Api);
  private readonly http = inject(HttpClient);
  private readonly avisos = inject(Avisos);
  private readonly sesion = inject(Sesion);

  protected readonly pagina = signal(0);
  protected readonly lista = leer<Pagina<Registro>>(() => this.api.ruta(`/registros?page=${this.pagina()}&size=20`));
  /** Vale para la empresa en la que se pidió: al cambiar de empresa se borra. */
  protected readonly resultado = linkedSignal<string, Verificacion | null>({ source: this.sesion.empresaId, computation: () => null });
  protected readonly comprobando = signal(false);
  protected readonly momento = momento;

  protected async comprobar(): Promise<void> {
    this.comprobando.set(true);
    try {
      this.resultado.set(await firstValueFrom(this.http.get<Verificacion>(this.api.ruta('/registros/verificacion'))));
    } catch (error) {
      this.avisos.mal(mensajeDe(error));
    } finally {
      this.comprobando.set(false);
    }
  }
}
