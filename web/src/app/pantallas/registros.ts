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
            <li >
              <div class="talon"><h-dibujo-huella [huella]="r.huella" /></div>
              <article [attr.aria-label]="'Registro ' + r.posicion">
                <div class="linea">
                  <h2>{{ r.posicion }}. <a [routerLink]="['../facturas', r.facturaId]">{{ r.numSerie }}</a></h2>
                  <span class="etiqueta {{ r.tipo }}">{{ r.tipo === 'ALTA' ? 'Alta' : 'Anulación' }}</span>
                  <span class="suave num">{{ momento(r.generado) }}</span>
                  <a class="xml" [href]="api.ruta('/registros/' + r.id + '/xml')" download>XML<span class="solo-lector"> del registro {{ r.posicion }}</span></a>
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
    .nota { margin-bottom: var(--e6); }
    .nota.bien { display: block; }
    .nota ul { margin-top: var(--e2); }
    strong { font-weight: 600; }
    .cadena { border-top: 1px solid var(--texto); }
    .cadena > li { display: grid; grid-template-columns: 3rem minmax(0, 1fr); gap: var(--e4); padding: var(--e4) 0; border-bottom: 1px solid var(--linea); }
    .talon h-dibujo-huella { width: 3rem; transition: color var(--tiempo); }
    .entera .talon h-dibujo-huella { color: var(--pagada); }
    article { display: grid; align-content: center; gap: var(--e1); }
    .linea { display: flex; flex-wrap: wrap; align-items: center; gap: var(--e1) var(--e4); }
    .xml { margin-left: auto; }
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
