import { Component, computed, inject, input, linkedSignal, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Api, mensajeDe } from '../comun/api';
import { Avisos } from '../comun/avisos';
import { Campo } from '../comun/campo';
import { euros, fecha, fechasDe, hoy, trimestreDe } from '../comun/formato';
import { Espera, leer } from '../comun/leer';
import { Paginador } from '../comun/paginador';
import { Sesion } from '../comun/sesion';
import { Cliente, FacturaResumen, NOMBRE_COBRO, NOMBRE_ESTADO, NOMBRE_FACTURA, Pagina, Sumas } from '../comun/tipos';
import { ClienteElegido, ElegirCliente, elegidoDe } from './elegir-cliente';

const ESTADOS = [
  { valor: 'BORRADOR', texto: 'Borradores' },
  { valor: 'EMITIDA', texto: 'Emitidas' },
  { valor: 'cobro:PENDIENTE', texto: 'Pendientes de cobro' },
  { valor: 'cobro:VENCIDA', texto: 'Vencidas' },
  { valor: 'cobro:COBRADA', texto: 'Cobradas' },
  { valor: 'ANULADA', texto: 'Anuladas' },
  { valor: 'DESCARTADA', texto: 'Descartadas' },
];
const ORDENES = [
  { valor: 'RECIENTES', texto: 'Más recientes' },
  { valor: 'VENCIMIENTO', texto: 'Vencen antes' },
  { valor: 'IMPORTE', texto: 'Mayor importe' },
  { valor: 'CLIENTE', texto: 'Cliente, de la A a la Z' },
];
const texto = (valor?: string) => valor ?? '';

/** Los periodos que más se buscan, con sus fechas de hoy. */
function periodos(): { valor: string; texto: string; desde: string; hasta: string }[] {
  const dia = new Date();
  const mes = (cuanto: number) => ({ desde: hoy(new Date(dia.getFullYear(), dia.getMonth() + cuanto, 1)), hasta: hoy(new Date(dia.getFullYear(), dia.getMonth() + cuanto + 1, 0)) });
  const trimestre = (cuanto: number) => fechasDe(trimestreDe(new Date(dia.getFullYear(), dia.getMonth() + cuanto * 3, 1)));
  const anio = (cual: number) => ({ desde: `${cual}-01-01`, hasta: `${cual}-12-31` });
  return [
    { valor: 'mes', texto: 'Este mes', ...mes(0) },
    { valor: 'mes-pasado', texto: 'El mes pasado', ...mes(-1) },
    { valor: 'trimestre', texto: 'Este trimestre', ...trimestre(0) },
    { valor: 'trimestre-pasado', texto: 'El trimestre pasado', ...trimestre(-1) },
    { valor: 'anio', texto: `Todo ${dia.getFullYear()}`, ...anio(dia.getFullYear()) },
    { valor: 'anio-pasado', texto: `Todo ${dia.getFullYear() - 1}`, ...anio(dia.getFullYear() - 1) },
  ];
}

@Component({
  selector: 'h-facturas',
  imports: [RouterLink, Campo, ElegirCliente, Espera, Paginador],
  template: `
    <div class="cabecera">
      <h1>Facturas</h1>
      @if (sesion.escribe()) { <a class="boton principal al-pulgar" routerLink="nueva">Nueva factura</a> }
    </div>
    <div class="filtros" role="search" [class.abiertos]="abiertos()">
      <h-campo class="buscar" etiqueta="Buscar" muestra="Número o cliente" tipo="search" [valor]="buscado()" (valorChange)="buscar($event)" />
      <button type="button" class="boton mas" [attr.aria-expanded]="abiertos()" (click)="abiertos.set(!abiertos())">Filtros{{ puestos() ? ' (' + puestos() + ')' : '' }}</button>
      <h-campo class="filtro" etiqueta="Estado" vacia="Todas" [opciones]="estados" [valor]="elegido()" (valorChange)="elegir($event)" />
      <h-elegir-cliente class="filtro cliente" [elegido]="cliente()" (elegidoChange)="filtrar({ clienteId: $event?.id ?? null })" />
      <h-campo class="filtro" etiqueta="Fecha" vacia="Cualquiera" [opciones]="periodos" [valor]="periodo()" (valorChange)="elegirPeriodo($event)" />
      @if (periodo() === 'fechas') {
        <h-campo class="filtro" etiqueta="Desde" tipo="date" [valor]="desde()" (valorChange)="filtrar({ desde: $event || null })" />
        <h-campo class="filtro" etiqueta="Hasta" tipo="date" [valor]="hasta()" (valorChange)="filtrar({ hasta: $event || null })" />
      }
      <h-campo class="filtro" etiqueta="Ordenar" [opciones]="ordenes" [valor]="orden() || 'RECIENTES'" (valorChange)="filtrar({ orden: $event === 'RECIENTES' ? null : $event })" />
      @if (puestos() || buscado()) { <button type="button" class="boton discreto filtro limpiar" (click)="limpiar()">Quitar filtros</button> }
    </div>
    @if (elegidas().size) {
      <div class="lote" role="status">
        <span>{{ elegidas().size === 1 ? '1 factura elegida' : elegidas().size + ' facturas elegidas' }}</span>
        <button type="button" class="boton" [disabled]="bajando()" [attr.aria-busy]="bajando()" (click)="descargar()">{{ bajando() ? 'Descargando…' : elegidas().size === 1 ? 'Descargar su PDF' : 'Descargar sus PDF' }}</button>
        <button type="button" class="boton discreto" (click)="elegidas.set(nadie)">No elegir ninguna</button>
      </div>
    }
    <h-espera [de]="lista" />
    @if (lista.datos(); as p) {
      @if (p.elementos.length) {
        <div class="tabla" tabindex="0" role="region" aria-label="Lista de facturas">
          <table>
            <thead><tr>
              <th class="casilla solo-ancho"><label><input type="checkbox" [checked]="todas()" [indeterminate]="elegidas().size && !todas()" (change)="elegirTodas()" /><span class="solo-lector">Elegir todas las de esta página</span></label></th>
              <th>Número</th><th>Cliente</th><th>Fecha</th><th>Vence</th><th>Estado</th><th class="importe">Total</th><th class="importe">Pendiente</th>
            </tr></thead>
            <tbody>
              @for (f of p.elementos; track f.id) {
                <tr [attr.aria-selected]="elegidas().has(f.id) ? true : null">
                  <td class="casilla solo-ancho">
                    @if (f.numero) { <label><input type="checkbox" [checked]="elegidas().has(f.id)" (change)="marcar(f.id)" /><span class="solo-lector">Elegir {{ f.numero }}</span></label> }
                  </td>
                  <td class="numero num">
                    <a [routerLink]="f.id">{{ f.numero ?? 'Sin número' }}</a>
                    @if (f.tipo !== 'F1') { <span class="chico suave tipo">{{ nombreTipo[f.tipo] }}</span> }
                    <span class="solo-movil suave">{{ fecha(f.fechaExpedicion) }}</span>
                  </td>
                  <td class="cliente"><span class="recorta" [title]="f.cliente ?? ''">{{ f.cliente ?? 'Sin cliente' }}</span></td>
                  <td class="num solo-ancho">{{ fecha(f.fechaExpedicion) || '–' }}</td>
                  <td class="num solo-ancho" [class.tarde]="f.cobro === 'VENCIDA'">{{ fecha(f.vencimiento) || '–' }}</td>
                  <td class="estado"><span class="etiqueta {{ f.cobro ?? f.estado }}">{{ f.cobro ? nombreCobro[f.cobro] : nombreEstado[f.estado] }}</span></td>
                  <td class="importe total">{{ euros(f.total) }}</td>
                  <td class="importe solo-ancho">{{ f.pendiente && f.pendiente !== '0.00' ? euros(f.pendiente) : '–' }}</td>
                </tr>
              }
            </tbody>
            @if (sumas.datos(); as s) {
              <tfoot><tr>
                <td class="solo-ancho"></td>
                <th colspan="5" scope="row">{{ s.facturas === 1 ? '1 factura' : s.facturas + ' facturas' }}<span class="chico suave aclara">Los borradores y las anuladas no suman</span></th>
                <td class="importe"><span class="solo-movil chico suave">Total</span>{{ euros(s.total) }}</td>
                <td class="importe"><span class="solo-movil chico suave">Pendiente</span>{{ euros(s.pendiente) }}</td>
              </tr></tfoot>
            }
          </table>
        </div>
        <h-paginador [pagina]="p.pagina" [paginas]="p.paginas" (paginaChange)="filtrar({ pagina: $event || null })" />
      } @else if (puestos() || buscado()) {
        <div class="vacio">
          <h2>Ninguna factura coincide</h2>
          <p>Prueba con parte del número o del nombre, o quita algún filtro.</p>
          <button type="button" class="boton" (click)="limpiar()">Quitar filtros</button>
        </div>
      } @else {
        <div class="vacio">
          <h2>Todavía no hay facturas</h2>
          <p>Cuando crees la primera, aparecerá aquí como borrador hasta que la emitas.</p>
          @if (sesion.escribe()) { <a class="boton" routerLink="nueva">Crear la primera</a> }
        </div>
      }
    }
  `,
  styles: `
    .filtros { display: grid; grid-template-columns: minmax(12rem, 1.4fr) repeat(4, minmax(8.5rem, 1fr)); }
    .mas { display: none; }
    .limpiar { justify-self: start; margin-left: calc(-1 * var(--e2)); }
    .lote { display: flex; flex-wrap: wrap; align-items: center; gap: var(--e2) var(--e4); margin-bottom: var(--e2); padding: var(--e2) var(--e4); border-radius: var(--radio); background: var(--seleccion); }

    td { vertical-align: middle; }
    .casilla { width: 2.5rem; padding-right: 0; }
    .casilla label { display: grid; place-items: center start; min-height: 1.5rem; cursor: pointer; }
    input[type='checkbox'] { width: 1.125rem; height: 1.125rem; margin: 0; accent-color: var(--accion); cursor: pointer; }
    .tipo { display: block; }
    td.cliente { width: 34%; max-width: 0; }
    .recorta { display: block; }
    .total { font-weight: 500; }
    .tarde { color: var(--vencida); font-weight: 500; }
    tfoot th { white-space: nowrap; }
    .aclara { margin-left: var(--e3); }

    @media (max-width: 64rem) { .filtros { grid-template-columns: repeat(3, minmax(0, 1fr)); } .buscar { grid-column: span 2; } }
    /* En el móvil cada factura es una fila de dos renglones: quién y cuánto; cuál y cómo está. */
    @media (max-width: 48rem) {
      .filtros { grid-template-columns: minmax(0, 1fr) auto; align-items: end; }
      .buscar { grid-column: auto; }
      .mas { display: inline-flex; }
      .filtro { grid-column: 1 / -1; }
      .filtros:not(.abiertos) .filtro { display: none; }
      thead { position: absolute; width: 1px; height: 1px; overflow: hidden; clip-path: inset(50%); }
      table, tbody, tfoot { display: block; }
      .tabla { border-top: 1px solid var(--texto); }
      tbody tr { position: relative; display: grid; grid-template-columns: minmax(0, 1fr) auto; gap: var(--e1) var(--e4); padding: var(--e3) 0; border-bottom: 1px solid var(--linea); }
      tbody td { padding: 0; border: 0; }
      td.cliente { grid-area: 1 / 1; width: auto; max-width: none; font-weight: 500; }
      .total { grid-area: 1 / 2; font-weight: 600; }
      .numero { grid-area: 2 / 1; display: flex; flex-wrap: wrap; gap: 0 var(--e2); white-space: normal; }
      .numero a { color: var(--texto-2); }
      .numero a::after { content: ''; position: absolute; inset: 0; }
      .numero .tipo { order: 1; flex-basis: 100%; }
      .estado { grid-area: 2 / 2; text-align: right; }
      tfoot tr { display: grid; grid-template-columns: 1fr auto auto; gap: var(--e4); padding: var(--e3) 0; }
      tfoot :is(th, td) { padding: 0; }
      .aclara { display: none; }
    }
  `,
})
export class Facturas {
  protected readonly sesion = inject(Sesion);
  private readonly api = inject(Api);
  private readonly router = inject(Router);
  private readonly avisos = inject(Avisos);

  // Los filtros viven en la dirección: al volver de una factura siguen puestos.
  readonly estado = input('', { transform: texto });
  readonly cobro = input('', { transform: texto });
  readonly buscado = input('', { transform: texto, alias: 'texto' });
  readonly clienteId = input('', { transform: texto });
  readonly desde = input('', { transform: texto });
  readonly hasta = input('', { transform: texto });
  readonly orden = input('', { transform: texto });
  readonly pagina = input('', { transform: texto });

  protected readonly estados = ESTADOS;
  protected readonly ordenes = ORDENES;
  private readonly conFechas = periodos();
  protected readonly periodos = [...this.conFechas, { valor: 'fechas', texto: 'Entre dos fechas…' }];
  protected readonly elegido = computed(() => (this.cobro() ? `cobro:${this.cobro()}` : this.estado()));
  private readonly aMano = signal(false);
  protected readonly periodo = computed(() => {
    if (!this.desde() && !this.hasta()) return this.aMano() ? 'fechas' : '';
    return (!this.aMano() && this.conFechas.find((p) => p.desde === this.desde() && p.hasta === this.hasta())?.valor) || 'fechas';
  });
  protected readonly puestos = computed(() => [this.elegido(), this.clienteId(), this.desde() || this.hasta()].filter(Boolean).length);
  protected readonly abiertos = signal(false);

  private readonly suCliente = leer<Cliente>(() => (this.clienteId() ? this.api.ruta(`/clientes/${this.clienteId()}`) : undefined));
  protected readonly cliente = computed<ClienteElegido | null>(() => {
    const c = this.suCliente.datos();
    return this.clienteId() && c?.id === this.clienteId() ? elegidoDe(c) : null;
  });

  private readonly consulta = computed(() => {
    const filtros = { texto: this.buscado().trim(), estado: this.estado(), cobro: this.cobro(), clienteId: this.clienteId(), desde: this.desde(), hasta: this.hasta() };
    return new URLSearchParams(Object.entries(filtros).filter(([, valor]) => valor)).toString();
  });
  protected readonly lista = leer<Pagina<FacturaResumen>>(() =>
    this.api.ruta(`/facturas?${this.consulta()}&orden=${this.orden() || 'RECIENTES'}&page=${this.pagina() || 0}&size=20`),
  );
  protected readonly sumas = leer<Sumas>(() => this.api.ruta(`/facturas/sumas?${this.consulta()}`));

  protected readonly nadie: ReadonlySet<string> = new Set();
  /** Solo de la página a la vista: al cambiar de página o de filtro, se vacía. */
  protected readonly elegidas = linkedSignal<unknown, ReadonlySet<string>>({ source: () => this.lista.datos(), computation: () => this.nadie });
  private readonly conPdf = computed(() => (this.lista.datos()?.elementos ?? []).filter((f) => f.numero));
  protected readonly todas = computed(() => !!this.conPdf().length && this.elegidas().size === this.conPdf().length);
  protected readonly bajando = signal(false);

  protected readonly nombreCobro = NOMBRE_COBRO;
  protected readonly nombreEstado = NOMBRE_ESTADO;
  protected readonly nombreTipo = { ...NOMBRE_FACTURA, F2: 'Simplificada', R1: 'Rectificativa', R4: 'Rectificativa' };
  protected readonly euros = euros;
  protected readonly fecha = fecha;
  private espera = 0;

  protected buscar(valor: string): void {
    clearTimeout(this.espera);
    this.espera = setTimeout(() => this.filtrar({ texto: valor || null }), 250) as unknown as number;
  }

  protected elegir(valor: string): void {
    const cobro = valor.startsWith('cobro:') ? valor.slice(6) : null;
    this.filtrar({ cobro, estado: cobro ? null : valor || null });
  }

  protected elegirPeriodo(valor: string): void {
    this.aMano.set(valor === 'fechas');
    if (valor === 'fechas') return;
    const p = this.conFechas.find((x) => x.valor === valor);
    this.filtrar({ desde: p?.desde ?? null, hasta: p?.hasta ?? null });
  }

  protected limpiar(): void {
    this.aMano.set(false);
    this.filtrar({ estado: null, cobro: null, texto: null, clienteId: null, desde: null, hasta: null });
  }

  protected filtrar(cambios: Record<string, string | number | null>): void {
    clearTimeout(this.espera);
    if (!this.router.url.split('?')[0].endsWith('/facturas')) return;
    void this.router.navigate([], { queryParams: { pagina: null, ...cambios }, queryParamsHandling: 'merge', replaceUrl: true });
  }

  protected marcar(id: string): void {
    this.elegidas.update((antes) => {
      const despues = new Set(antes);
      if (!despues.delete(id)) despues.add(id);
      return despues;
    });
  }

  protected elegirTodas(): void {
    this.elegidas.set(this.todas() ? this.nadie : new Set(this.conPdf().map((f) => f.id)));
  }

  /** De una en una: el navegador las guarda por separado, cada una con su número. */
  protected async descargar(): Promise<void> {
    this.bajando.set(true);
    const facturas = this.conPdf().filter((f) => this.elegidas().has(f.id));
    try {
      for (const f of facturas) {
        const url = URL.createObjectURL(await this.api.descargar(`/facturas/${f.id}/pdf`));
        const enlace = Object.assign(document.createElement('a'), { href: url, download: `${f.numero}.pdf` });
        enlace.click();
        setTimeout(() => URL.revokeObjectURL(url), 10_000);
      }
      this.avisos.bien(facturas.length === 1 ? '1 PDF descargado' : `${facturas.length} PDF descargados`);
    } catch (error) {
      this.avisos.mal(mensajeDe(error));
    } finally {
      this.bajando.set(false);
    }
  }
}
