import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Api } from '../comun/api';
import { euros, fecha, hoy, mesCorto, mesLargo } from '../comun/formato';
import { Espera, leer } from '../comun/leer';
import { Sesion } from '../comun/sesion';
import { Inicio, NOMBRE_COBRO } from '../comun/tipos';

@Component({
  selector: 'h-inicio',
  imports: [RouterLink, Espera],
  template: `
    <div class="cabecera">
      <h1>Inicio</h1>
      @if (sesion.escribe()) { <a class="boton principal" routerLink="../facturas/nueva">Nueva factura</a> }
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
        <div class="resumen">
          <section class="facturado" aria-labelledby="facturado">
            <h2 id="facturado">Facturado en {{ mesLargo(actual()!.mes) }}</h2>
            <p class="grande ancha num">{{ euros(actual()!.base) }}</p>
            <p class="suave">Sin IVA. En todo {{ actual()!.mes.slice(0, 4) }}: <strong class="num">{{ euros(d.esteAnio) }}</strong></p>
            <div class="grafico" aria-hidden="true">
              @for (b of barras(); track b.mes) {
                <div class="mes" [class.ultimo]="$last">
                  <span class="bocadillo num">{{ mesLargo(b.mes) }}: <strong>{{ euros(b.base) }}</strong></span>
                  <span class="hueco"><span class="barra" [style.height.%]="b.alto"></span></span>
                  <span class="pie chico">{{ mesCorto(b.mes) }}</span>
                </div>
              }
            </div>
            <details>
              <summary>Ver las cifras de cada mes</summary>
              <table>
                <thead><tr><th>Mes</th><th class="derecha">Facturado sin IVA</th></tr></thead>
                <tbody>@for (m of d.meses; track m.mes) { <tr><td>{{ mesLargo(m.mes) }} de {{ m.mes.slice(0, 4) }}</td><td class="derecha num">{{ euros(m.base) }}</td></tr> }</tbody>
              </table>
            </details>
          </section>
          <div class="copias">
          <a class="copia picado" [class.PENDIENTE]="d.porCobrar.facturas" routerLink="../facturas" [queryParams]="{ cobro: 'PENDIENTE' }">
            <h2>Por cobrar</h2>
            <p class="valor ancha num">{{ euros(d.porCobrar.importe) }}</p>
            <p>{{ cuantas(d.porCobrar.facturas) }}</p>
          </a>
          <a class="copia picado" [class.VENCIDA]="d.vencido.facturas" routerLink="../facturas" [queryParams]="{ cobro: 'VENCIDA' }">
            <h2>Vencido</h2>
            <p class="valor ancha num">{{ euros(d.vencido.importe) }}</p>
            <p>{{ d.vencido.facturas ? cuantas(d.vencido.facturas) : 'Nadie se retrasa' }}</p>
          </a>
          <a class="copia picado" routerLink="../facturas" [queryParams]="{ estado: 'BORRADOR' }">
            <h2>Sin emitir</h2>
            <p class="valor ancha num">{{ d.borradores }}</p>
            <p>{{ d.borradores === 1 ? 'Borrador por terminar' : 'Borradores por terminar' }}</p>
          </a>
          </div>
        </div>
          <section class="urgentes" aria-labelledby="urgentes">
            <h2 id="urgentes">Lo próximo que te tienen que pagar</h2>
            <ul>
              @for (u of d.urgentes; track u.facturaId) {
                <li>
                  <a class="num" [routerLink]="['../facturas', u.facturaId]">{{ u.numero }}</a>
                  <span class="cliente">{{ u.cliente ?? 'Sin cliente' }}</span>
                  <span class="cuando"><span class="etiqueta {{ u.estado }}">{{ nombreCobro[u.estado] }}</span>@if (u.vencimiento) { <span class="suave">{{ plazo(u.vencimiento, u.estado) }}</span> }</span>
                  <strong class="num">{{ euros(u.pendiente) }}</strong>
                </li>
              } @empty {
                <li class="suave">No te deben nada.</li>
              }
            </ul>
          </section>
      }
    }
  `,
  styles: `
    .resumen { display: grid; grid-template-columns: minmax(0, 1fr); gap: 1.75rem; }
    .facturado { display: flex; flex-direction: column; min-width: 0; }
    .grande { font-size: clamp(2.5rem, 1.6rem + 4vw, 4rem); line-height: 1.05; letter-spacing: -0.035em; margin: 0.35rem 0 0.5rem; }
    .grafico { display: flex; flex: 1; gap: 2px; margin-top: 2.5rem; }
    .mes { position: relative; display: flex; flex-direction: column; flex: 1; min-width: 0; text-align: center; }
    .hueco { display: flex; flex: 1; align-items: end; justify-content: center; min-height: 9rem; border-bottom: 2px solid var(--tinta); }
    .mes:hover .hueco { background: var(--hundido); }
    .barra { width: min(72%, 3rem); background: var(--calco); }
    .pie { padding-top: 0.4rem; color: var(--suave); }
    .ultimo .pie { color: var(--tinta); font-weight: 700; }
    .bocadillo { position: absolute; z-index: 1; left: 50%; top: -2.25rem; translate: -50%; padding: 0.25rem 0.6rem; border-radius: var(--radio); background: var(--tinta); color: var(--fondo); font-size: 0.8125rem; opacity: 0; pointer-events: none; }
    .mes:nth-child(-n + 3) .bocadillo { left: 0; translate: none; }
    .mes:nth-last-child(-n + 3) .bocadillo { left: auto; right: 0; translate: none; }
    .mes:hover .bocadillo { opacity: 1; }
    details { margin-top: 0.75rem; }
    summary { width: fit-content; padding: 0.35rem 0; color: var(--calco); font-weight: 600; cursor: pointer; }
    details td, details th { padding: 0.35rem 0.25rem; }

    /* Tres copias del mismo talonario. Sin nada pendiente, el papel no lleva color. */
    .copias { display: grid; }
    .copias .copia { display: grid; align-content: center; gap: 0.1rem; color: inherit; text-decoration: none; background-color: var(--copia, var(--hundido)); }
    .copias .copia:hover .valor { text-decoration: underline; text-decoration-thickness: 3px; text-underline-offset: 0.15em; }
    .copias h2 { font-size: 1rem; font-weight: 600; font-stretch: 100%; }
    .valor { font-size: 2rem; line-height: 1.15; }

    .urgentes { margin-top: 2.75rem; }
    .urgentes h2 { padding-bottom: 0.6rem; border-bottom: 2px solid var(--tinta); }
    .urgentes li { display: grid; grid-template-columns: minmax(0, 1fr) auto; align-items: center; gap: 0.25rem 1.25rem; padding: 0.7rem 0; border-bottom: 1px solid var(--raya); }
    .urgentes li:not(.suave):hover { background: var(--hundido); }
    .urgentes a { font-weight: 600; text-decoration-color: transparent; }
    .urgentes a:hover { text-decoration-color: currentColor; }
    .urgentes strong { grid-area: 1 / 2; }
    .cliente, .cuando { grid-column: 1 / -1; overflow-wrap: anywhere; }
    .cuando { display: flex; flex-wrap: wrap; align-items: center; gap: 0.25rem 0.6rem; }

    .pasos h2 { font-size: 1.5rem; font-stretch: 116%; margin-bottom: 1.5rem; }
    .pasos ol { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 16rem), 1fr)); gap: 1.5rem; }
    .pasos li { padding-top: 1rem; border-top: 2px solid var(--tinta); }
    .pasos a { font-size: 1.125rem; font-weight: 650; }

    @media (max-width: 40rem) {
      .copias { grid-template-columns: 1fr 1fr; }
      .copias .copia { padding: 0.9rem 0.875rem; }
      .copias .copia:first-child { grid-column: 1 / -1; }
      .copias .copia:not(:first-child) .valor { font-size: 1.375rem; }
      .copias p:last-child { font-size: 0.875rem; }
      .mes:nth-child(odd) .pie { visibility: hidden; }
    }
    @media (min-width: 64rem) {
      .urgentes li { grid-template-columns: 9rem minmax(0, 1fr) minmax(0, 19rem) 8rem; padding-inline: 0.75rem; }
      .urgentes strong { grid-area: auto; text-align: right; }
      .cliente, .cuando { grid-column: auto; }
      .urgentes li.suave { display: block; }
    }
    @media (min-width: 40.01rem) and (max-width: 59.99rem) { .copias { grid-template-columns: repeat(3, 1fr); } .copias .valor { font-size: 1.625rem; } }
    @media (min-width: 60rem) { .resumen { grid-template-columns: minmax(0, 1.75fr) minmax(18rem, 1fr); gap: 3.5rem; } .copias { grid-template-rows: repeat(3, 1fr); } }
  `,
})
export class PantallaInicio {
  protected readonly sesion = inject(Sesion);
  private readonly api = inject(Api);
  protected readonly inicio = leer<Inicio>(() => this.api.ruta('/inicio'));

  protected readonly actual = computed(() => this.inicio.datos()?.meses.at(-1));
  /** Solo para dibujar la altura se pasa el importe a `number`. Lo que se lee es el texto del servidor. */
  protected readonly barras = computed(() => {
    const meses = this.inicio.datos()?.meses ?? [];
    const mayor = Math.max(1, ...meses.map((m) => Number(m.base)));
    return meses.map((m) => ({ ...m, alto: Math.max(0, (Number(m.base) / mayor) * 100) }));
  });

  protected readonly nombreCobro = NOMBRE_COBRO;
  protected readonly euros = euros;
  protected readonly plazo = (dia: string, estado: string) => (dia === hoy() ? 'vence hoy' : `${estado === 'VENCIDA' ? 'venció' : 'vence'} el ${fecha(dia)}`);
  protected readonly mesCorto = mesCorto;
  protected readonly mesLargo = mesLargo;
  protected readonly cuantas = (n: number) => (n === 1 ? '1 factura' : `${n} facturas`);
}
