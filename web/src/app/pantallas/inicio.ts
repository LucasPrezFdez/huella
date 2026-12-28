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
        <section class="papel seccion pasos" aria-labelledby="pasos">
          <h2 id="pasos">Tu primera factura, en tres pasos</h2>
          <ol>
            <li><a routerLink="../clientes">Añade un cliente</a><p class="suave">Con su NIF y su domicilio, que salen en la factura.</p></li>
            <li><a routerLink="../productos">Guarda lo que vendes</a><p class="suave">Así el precio y el IVA se rellenan solos. Puedes saltártelo.</p></li>
            <li><a routerLink="../facturas/nueva">Haz la factura</a><p class="suave">Se guarda como borrador hasta que la emitas.</p></li>
          </ol>
        </section>
      } @else {
        <div class="cifras">
          <div class="papel cifra">
            <h2>Facturado en {{ mesLargo(actual()!.mes) }}</h2>
            <p class="valor num">{{ euros(actual()!.base) }}</p>
            <p class="suave chico">Sin IVA. En {{ actual()!.mes.slice(0, 4) }}: <span class="num">{{ euros(d.esteAnio) }}</span></p>
          </div>
          <a class="papel cifra" routerLink="../facturas" [queryParams]="{ cobro: 'PENDIENTE' }">
            <h2>Por cobrar</h2>
            <p class="valor num">{{ euros(d.porCobrar.importe) }}</p>
            <p class="suave chico">{{ cuantas(d.porCobrar.facturas) }}</p>
          </a>
          <a class="papel cifra" [class.mal]="d.vencido.facturas" routerLink="../facturas" [queryParams]="{ cobro: 'VENCIDA' }">
            <h2>Vencido</h2>
            <p class="valor num">{{ euros(d.vencido.importe) }}</p>
            <p class="suave chico">{{ d.vencido.facturas ? cuantas(d.vencido.facturas) : 'Nadie se retrasa' }}</p>
          </a>
          <a class="papel cifra" routerLink="../facturas" [queryParams]="{ estado: 'BORRADOR' }">
            <h2>Sin emitir</h2>
            <p class="valor num">{{ d.borradores }}</p>
            <p class="suave chico">{{ d.borradores === 1 ? 'Borrador por terminar' : 'Borradores por terminar' }}</p>
          </a>
        </div>
        <div class="dos">
          <section class="papel seccion" aria-labelledby="por-meses">
            <h2 id="por-meses">Facturado cada mes, sin IVA</h2>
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
              <summary>Ver las cifras</summary>
              <table>
                <thead><tr><th>Mes</th><th class="derecha">Facturado</th></tr></thead>
                <tbody>@for (m of d.meses; track m.mes) { <tr><td>{{ mesLargo(m.mes) }} de {{ m.mes.slice(0, 4) }}</td><td class="derecha num">{{ euros(m.base) }}</td></tr> }</tbody>
              </table>
            </details>
          </section>
          <section class="papel seccion" aria-labelledby="urgentes">
            <h2 id="urgentes">Lo próximo que te tienen que pagar</h2>
            <ul>
              @for (u of d.urgentes; track u.facturaId) {
                <li>
                  <div>
                    <a class="num" [routerLink]="['../facturas', u.facturaId]">{{ u.numero }}</a> <span class="etiqueta {{ u.estado }}">{{ nombreCobro[u.estado] }}</span>
                    <p class="suave chico">{{ u.cliente ?? 'Sin cliente' }}@if (u.vencimiento) { · {{ plazo(u.vencimiento, u.estado) }} }</p>
                  </div>
                  <strong class="num">{{ euros(u.pendiente) }}</strong>
                </li>
              } @empty {
                <li class="suave">No te deben nada.</li>
              }
            </ul>
          </section>
        </div>
      }
    }
  `,
  styles: `
    .cifras { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 13rem), 1fr)); gap: 1rem; margin-bottom: 1.25rem; }
    .cifra { display: grid; gap: 0.15rem; padding: 1rem 1.25rem; color: inherit; text-decoration: none; transition: border-color 0.12s; }
    a.cifra:hover { color: inherit; border-color: var(--marca); }
    .cifra h2 { font-size: 0.875rem; font-weight: 550; color: var(--suave); }
    .valor { font-size: 1.625rem; line-height: 1.25; font-weight: 700; letter-spacing: -0.015em; }
    .mal { border-color: var(--sello); }
    .mal .valor { color: var(--sello); }
    .dos { display: grid; grid-template-columns: minmax(0, 1fr); gap: 1.25rem; align-items: start; }
    .grafico { display: flex; gap: 2px; margin-top: 2.5rem; }
    .mes { position: relative; flex: 1; min-width: 0; text-align: center; }
    .hueco { display: flex; align-items: end; justify-content: center; height: 10rem; border-bottom: 1px solid var(--borde); }
    .mes:hover .hueco { background: var(--hundido); }
    .barra { width: min(100%, 1.5rem); border-radius: 4px 4px 0 0; background: var(--marca); }
    .pie { display: block; padding-top: 0.35rem; color: var(--suave); }
    .ultimo .pie { color: var(--tinta); font-weight: 650; }
    .bocadillo { position: absolute; z-index: 1; left: 50%; top: -2.25rem; translate: -50%; padding: 0.25rem 0.6rem; border-radius: 6px; background: var(--tinta); color: var(--papel); font-size: 0.8125rem; opacity: 0; pointer-events: none; }
    .mes:nth-child(-n + 3) .bocadillo { left: 0; translate: none; }
    .mes:nth-last-child(-n + 3) .bocadillo { left: auto; right: 0; translate: none; }
    .mes:hover .bocadillo { opacity: 1; }
    details { margin-top: 1rem; }
    summary { width: fit-content; color: var(--marca); font-weight: 550; cursor: pointer; }
    details td, details th { padding: 0.35rem 0.25rem; }
    li { display: flex; justify-content: space-between; align-items: start; gap: 1rem; padding: 0.75rem 0; border-top: 1px solid var(--raya); }
    li:first-child { border-top: 0; padding-top: 0; }
    li:last-child { padding-bottom: 0; }
    li a { font-weight: 550; }
    .pasos ol { counter-reset: paso; }
    .pasos li { display: block; counter-increment: paso; padding-left: 3rem; position: relative; }
    .pasos li::before { content: counter(paso); position: absolute; left: 0; display: grid; place-items: center; width: 2rem; height: 2rem; border-radius: 99px; background: var(--marca-suave); color: var(--marca-fuerte); font-weight: 700; }
    @media (max-width: 40rem) {
      .cifras { grid-template-columns: 1fr 1fr; gap: 0.75rem; }
      .cifra { padding: 0.75rem; align-content: start; }
      .valor { font-size: 1.25rem; }
    }
    @media (max-width: 40rem) { .mes:nth-child(odd) .pie { visibility: hidden; } }
    @media (min-width: 75rem) { .dos { grid-template-columns: minmax(0, 1.4fr) minmax(0, 1fr); } }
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
