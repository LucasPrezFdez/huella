import { Component, computed, inject, viewChild } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Api } from '../comun/api';
import { euros, fecha, mesCorto, mesLargo, plazo } from '../comun/formato';
import { Espera, leer } from '../comun/leer';
import { Sesion } from '../comun/sesion';
import { Inicio } from '../comun/tipos';
import { AnotarCobro } from './anotar-cobro';

@Component({
  selector: 'h-inicio',
  imports: [AnotarCobro, RouterLink, Espera],
  template: `
    <div class="cabecera">
      <h1>Inicio</h1>
      @if (sesion.escribe()) { <a class="boton principal al-pulgar" routerLink="../facturas/nueva">Nueva factura</a> }
    </div>
    <h-espera [de]="inicio" />
    @if (inicio.datos(); as d) {
      @if (d.sinFacturas && sesion.escribe()) {
        <section class="pasos" aria-labelledby="pasos">
          <h2 id="pasos">Tu primera factura, en tres pasos</h2>
          <ol>
            <li><a routerLink="../clientes">Añade un cliente</a><p class="suave">Con su NIF y su domicilio, que salen en la factura.</p></li>
            <li><a routerLink="../productos">Guarda lo que vendes</a><p class="suave">Así el precio y el IVA se rellenan solos. Puedes saltártelo.</p></li>
            <li><a routerLink="../facturas/nueva">Haz la factura</a><p class="suave">Se guarda como borrador hasta que la emitas.</p></li>
          </ol>
        </section>
      } @else {
        <div class="cifras">
          <div class="cobrado">
            <p class="titulo">Cobrado en {{ actual()!.mes.slice(0, 4) }}</p>
            <p class="cifra">{{ euros(d.cobradoEsteAnio) }}</p>
            <p class="suave">Devoluciones ya restadas</p>
          </div>
          <a class="pendiente" routerLink="../facturas" [queryParams]="{ cobro: 'PENDIENTE' }">
            <p class="titulo">Pendiente de cobro</p>
            <p class="cifra">{{ euros(d.porCobrar.importe) }}</p>
            <p class="suave">{{ cuantas(d.porCobrar.facturas) }}{{ d.vencido.facturas ? ', incluidas las vencidas' : '' }}</p>
          </a>
          <a class="vencido" routerLink="../facturas" [queryParams]="{ cobro: 'VENCIDA' }">
            <p class="titulo">Vencido</p>
            <p class="cifra" [class.mal]="d.vencido.facturas">{{ euros(d.vencido.importe) }}</p>
            <p class="suave">{{ d.vencido.facturas ? cuantas(d.vencido.facturas) + ' con retraso' : 'Nadie se retrasa' }}</p>
          </a>
          @if (d.vencido.facturas) {
            <div class="parte" aria-hidden="true"><span [style.width.%]="parteVencida()"></span></div>
          }
        </div>

        <section aria-labelledby="urgentes">
          <h2 id="urgentes">{{ d.vencido.facturas ? 'Requieren atención' : 'Próximos cobros' }}</h2>
          @if (d.urgentes.length) {
            <div class="tabla" tabindex="0" role="region" aria-label="Lista de cobros pendientes">
              <table>
                <thead><tr><th class="solo-ancho">Número</th><th>Cliente</th><th class="solo-ancho">Vence</th><th class="solo-ancho">Plazo</th><th class="importe">Pendiente</th><th class="solo-ancho"><span class="solo-lector">Acciones</span></th></tr></thead>
                <tbody>
                  @for (u of d.urgentes; track u.facturaId) {
                    <tr [class.vencida]="u.estado === 'VENCIDA'">
                      <td class="num solo-ancho"><a [routerLink]="['../facturas', u.facturaId]">{{ u.numero }}</a></td>
                      <td class="cliente">
                        <span class="solo-ancho recorta" [title]="u.cliente ?? ''">{{ u.cliente ?? 'Sin cliente' }}</span>
                        <span class="solo-movil"><a [routerLink]="['../facturas', u.facturaId]">{{ u.cliente ?? 'Sin cliente' }}</a><span class="suave">{{ u.numero }}</span></span>
                      </td>
                      <td class="num solo-ancho">{{ fecha(u.vencimiento) || '–' }}</td>
                      <td class="plazo solo-ancho">{{ plazo(u.vencimiento) }}</td>
                      <td class="importe"><strong>{{ euros(u.pendiente) }}</strong><span class="solo-movil plazo">{{ plazo(u.vencimiento) }}</span></td>
                      <td class="importe accion solo-ancho">
                        @if (sesion.escribe() && u.estado === 'VENCIDA') { <button type="button" class="boton discreto" (click)="cobro().abrir(u)">Anotar cobro<span class="solo-lector"> de {{ u.numero }}</span></button> }
                      </td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          } @else {
            <p class="suave nada">No te deben nada.</p>
          }
          <p class="enlaces">
            @if (d.porCobrar.facturas > d.urgentes.length) { <a routerLink="../facturas" [queryParams]="{ cobro: 'PENDIENTE', orden: 'VENCIMIENTO' }">Ver las {{ d.porCobrar.facturas }} pendientes</a> }
            @if (d.borradores) { <a routerLink="../facturas" [queryParams]="{ estado: 'BORRADOR' }">{{ d.borradores === 1 ? '1 borrador sin emitir' : d.borradores + ' borradores sin emitir' }}</a> }
          </p>
        </section>

        <section class="facturado" aria-labelledby="facturado">
          <h2 id="facturado">Facturado sin IVA</h2>
          <p class="suave">{{ euros(actual()!.base) }} en {{ mesLargo(actual()!.mes) }} y {{ euros(d.esteAnio) }} en todo {{ actual()!.mes.slice(0, 4) }}</p>
          <div class="grafico" aria-hidden="true">
            @for (b of barras(); track b.mes) {
              <div class="mes" [class.ultimo]="$last">
                <span class="bocadillo">{{ mesLargo(b.mes) }}: {{ euros(b.base) }}</span>
                <span class="sitio"><span class="barra" [style.height.%]="b.alto"></span></span>
                <span class="chico suave">{{ mesCorto(b.mes) }}</span>
              </div>
            }
          </div>
          <details>
            <summary>Ver las cifras de cada mes</summary>
            <table>
              <thead><tr><th>Mes</th><th class="importe">Facturado sin IVA</th></tr></thead>
              <tbody>@for (m of d.meses; track m.mes) { <tr><td>{{ mesLargo(m.mes) }} de {{ m.mes.slice(0, 4) }}</td><td class="importe">{{ euros(m.base) }}</td></tr> }</tbody>
            </table>
          </details>
        </section>
      }
    }
    <h-anotar-cobro (anotado)="inicio.repetir()" />
  `,
  styles: `
    .cifras { grid-template-columns: repeat(3, minmax(0, 1fr)); }
    .cifras a:hover { text-decoration: none; }
    .cifras a:hover .titulo { color: var(--accion); text-decoration: underline; }
    /* Cuánto de lo pendiente está ya vencido. Ocupa solo esas dos columnas. */
    .cifras .parte { grid-column: 2 / -1; height: 6px; margin: calc(-1 * var(--e2)) 0 0 var(--e6); padding: 0; border: 0; border-radius: 3px; background: var(--barra); overflow: hidden; }
    .parte span { display: block; height: 100%; margin-left: auto; background: var(--vencida); }
    section + section { margin-top: var(--e10); }
    h2 { margin-bottom: var(--e1); }
    .cliente { width: 40%; max-width: 0; }
    .solo-ancho.recorta { display: block; }
    td { vertical-align: middle; }
    strong { font-weight: 600; }
    .plazo { color: var(--texto-2); }
    .vencida .plazo { color: var(--vencida); font-weight: 500; }
    .accion { width: 8rem; }
    .accion .boton { margin-block: calc(-1 * var(--e3)); }
    .enlaces { display: flex; flex-wrap: wrap; gap: var(--e6); padding-top: var(--e3); }
    .nada { padding: var(--e4) 0; border-block: 1px solid var(--linea); }

    .grafico { display: flex; margin-top: var(--e8); }
    .mes { position: relative; display: grid; gap: var(--e1); flex: 1; min-width: 0; text-align: center; }
    .sitio { display: flex; align-items: end; justify-content: center; height: 7rem; border-bottom: 1px solid var(--texto); }
    .mes:hover .sitio { background: var(--fondo); }
    .barra { width: min(64%, 3rem); border-radius: 2px 2px 0 0; background: var(--barra); }
    .ultimo .barra { background: var(--texto); }
    .ultimo .suave { color: var(--texto); font-weight: 600; }
    .bocadillo { position: absolute; z-index: 1; left: 50%; top: -1.75rem; translate: -50%; padding: var(--e1) var(--e2); border-radius: var(--radio); background: var(--texto); color: var(--superficie); font: var(--letra-12); white-space: nowrap; opacity: 0; pointer-events: none; }
    .mes:nth-child(-n + 3) .bocadillo { left: 0; translate: none; }
    .mes:nth-last-child(-n + 3) .bocadillo { left: auto; right: 0; translate: none; }
    .mes:hover .bocadillo { opacity: 1; }
    summary { display: inline-flex; align-items: center; width: fit-content; min-height: var(--alto); color: var(--accion); cursor: pointer; }
    details table { max-width: 28rem; }
    details :is(td, th) { padding-block: var(--e1); }

    .pasos h2 { margin-bottom: var(--e4); font: 600 var(--letra-20); }
    .pasos ol { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 16rem), 1fr)); gap: var(--e6); counter-reset: paso; }
    .pasos li { counter-increment: paso; padding-top: var(--e4); border-top: 1px solid var(--texto); }
    .pasos li::before { content: counter(paso) '. '; font-weight: 600; }
    .pasos a { font: 600 var(--letra-16); }

    @media (max-width: 48rem) {
      .cifras { grid-template-columns: 1fr 1fr; row-gap: var(--e4); }
      .cifras > * + * { padding-left: 0; border-left: 0; }
      .cifras .pendiente { order: -2; grid-column: 1 / -1; }
      .cifras .parte { order: -1; grid-column: 1 / -1; margin: 0; }
      .cifras .vencido { order: 0; }
      .cifras .cobrado { order: 1; padding-left: var(--e4); border-left: 1px solid var(--linea); }
      .cifras :is(.vencido, .cobrado) .cifra { font: 600 var(--letra-20); }
      .cifras :is(.vencido, .cobrado) .suave { font: var(--letra-12); }
      thead { display: none; }
      .tabla { border-top: 1px solid var(--texto); }
      .cliente { width: auto; max-width: none; overflow-wrap: anywhere; }
      /* Se toca toda la fila. */
      tr { position: relative; }
      .cliente a { display: block; color: var(--texto); font-weight: 500; }
      .cliente a::after { content: ''; position: absolute; inset: 0; }
      .bocadillo { display: none; }
      .mes:nth-child(odd) .suave { visibility: hidden; }
    }
  `,
})
export class PantallaInicio {
  protected readonly sesion = inject(Sesion);
  private readonly api = inject(Api);
  protected readonly cobro = viewChild.required(AnotarCobro);
  protected readonly inicio = leer<Inicio>(() => this.api.ruta('/inicio'));

  protected readonly actual = computed(() => this.inicio.datos()?.meses.at(-1));
  // Solo para dibujar se pasan los importes a `number`. Lo que se lee es el texto del servidor.
  protected readonly parteVencida = computed(() => {
    const d = this.inicio.datos();
    return d ? Math.max(1, (Number(d.vencido.importe) / Math.max(1, Number(d.porCobrar.importe))) * 100) : 0;
  });
  protected readonly barras = computed(() => {
    const meses = this.inicio.datos()?.meses ?? [];
    const mayor = Math.max(1, ...meses.map((m) => Number(m.base)));
    return meses.map((m) => ({ ...m, alto: Number(m.base) > 0 ? Math.max(2, (Number(m.base) / mayor) * 100) : 0 }));
  });

  protected readonly euros = euros;
  protected readonly fecha = fecha;
  protected readonly plazo = plazo;
  protected readonly mesCorto = mesCorto;
  protected readonly mesLargo = mesLargo;
  protected readonly cuantas = (n: number) => (n === 1 ? '1 factura' : `${n} facturas`);
}
