import { Component, DestroyRef, ElementRef, Injector, afterNextRender, computed, effect, inject, input, signal, untracked, viewChild } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Api, Errores } from '../comun/api';
import { Avisos } from '../comun/avisos';
import { Campo } from '../comun/campo';
import { Dialogo } from '../comun/dialogo';
import { aDecimal, aTexto, euros, fecha, hoy, menos, porcentaje, sinCeros, sumarDias } from '../comun/formato';
import { formulario } from '../comun/formulario';
import { Espera, leer } from '../comun/leer';
import { Sesion } from '../comun/sesion';
import { Cliente, Factura, FacturaResumen, NOMBRE_FACTURA, Pagina, Producto, Serie, TipoFactura, TipoIva, TipoSerie, Totales } from '../comun/tipos';
import { ClienteElegido, ElegirCliente, elegidoDe } from './elegir-cliente';
import { FormularioCliente } from './formulario-cliente';
import { DatosDeHoja, HojaFactura } from './hoja-factura';

interface LineaEditable { id: number; descripcion: string; cantidad: string; precio: string; descuento: string; tipoIva: string }

type LineaCalculable = Omit<LineaEditable, 'id' | 'descripcion'>;

const SERIES: Record<TipoFactura, TipoSerie[]> = {
  F1: ['ORDINARIA', 'PRUEBAS'], F2: ['SIMPLIFICADA', 'PRUEBAS'], R1: ['RECTIFICATIVA'], R4: ['RECTIFICATIVA'], R5: ['RECTIFICATIVA_SIMPLIFICADA'],
};
const NUMEROS = { cantidad: 'Escribe la cantidad', precio: 'Escribe el precio', descuento: 'Escribe el descuento, o 0' } as const;

@Component({
  selector: 'h-editor-factura',
  imports: [RouterLink, Campo, Dialogo, ElegirCliente, Espera, FormularioCliente, HojaFactura],
  template: `
    <p class="volver"><a [routerLink]="salida()">‹ {{ facturaId() ? 'Volver al borrador' : 'Facturas' }}</a></p>
    @if (facturaId()) { <h-espera [de]="original" /> }
    @if (listo()) {
      <div class="cabecera">
        <div>
          <h1>{{ rectificada() ? 'Factura rectificativa' : facturaId() ? 'Cambiar el borrador' : 'Nueva factura' }}</h1>
          @if (rectificada(); as r) { <p>Corrige la factura {{ r.numero }} por diferencias: las cantidades en negativo abonan. Quita o cambia las líneas que no toquen.</p> }
        </div>
        @if (guardadoAqui()) { <p class="aqui">Guardado en este navegador a las {{ guardadoAqui() }}</p> }
      </div>
      <form novalidate [inert]="form.enviando()" (submit)="$event.preventDefault(); emitir()">
        <div class="principal">
          <section class="pila" aria-label="Datos de la factura">
            @if (!rectificada()) {
              <fieldset class="opciones">
                <legend class="solo-lector">Tipo de factura</legend>
                <label><input type="radio" name="tipo" [checked]="tipo() === 'F1'" (change)="cambiarTipo('F1')" />Completa</label>
                <label><input type="radio" name="tipo" [checked]="tipo() === 'F2'" (change)="cambiarTipo('F2')" />Simplificada, sin cliente</label>
              </fieldset>
            }
            <div class="casillas">
              @if (llevaCliente()) {
                <h-elegir-cliente class="cliente" [crear]="true" [bloqueado]="!!rectificada()" [(elegido)]="cliente" (nuevo)="abrirCliente($event)" [error]="form.errores()['clienteId']" />
              }
              @if (!rectificada()) {
                <h-campo etiqueta="Plazo de pago" [opciones]="plazos()" [ayuda]="vencera()" [(valor)]="diasPago" [error]="form.errores()['diasPago']" />
              }
              @if (llevaCliente()) {
                <h-campo etiqueta="Retención de IRPF" [opciones]="retenciones" [bloqueado]="!!rectificada()" [(valor)]="retencion" [error]="form.errores()['retencion']" />
              }
            </div>
            @if (rectificada()) {
              <h-campo etiqueta="Motivo" [obligatorio]="true" [maximo]="250" [(valor)]="motivo" [error]="form.errores()['motivo']" />
            }
            <details [open]="!!fechaOperacion() || !!form.errores()['serieId'] || !!form.errores()['fechaOperacion'] || !seriesPosibles().length">
              <summary>Serie y fecha de la operación</summary>
              <div class="casillas">
                <h-campo etiqueta="Serie" [opciones]="seriesPosibles()" [vacia]="seriesPosibles().length ? null : 'No hay ninguna'" [(valor)]="serieId" [error]="form.errores()['serieId']" />
                <h-campo etiqueta="Fecha de la operación" tipo="date" ayuda="Solo si no es la de la factura." [(valor)]="fechaOperacion" [error]="form.errores()['fechaOperacion']" />
              </div>
            </details>
          </section>

          <section aria-labelledby="titulo-lineas">
            <h2 id="titulo-lineas">Líneas</h2>
            <div class="fila titulos" aria-hidden="true">
              <span>Descripción</span><span class="importe">Cantidad</span><span class="importe">Precio sin IVA</span><span class="importe">Dto. %</span><span>IVA</span><span class="importe">Importe</span><span></span>
            </div>
            <datalist id="lista-productos">@for (p of productos.datos()?.elementos; track p.id) { <option [value]="p.nombre"></option> }</datalist>
            <ol>
              @for (l of lineas(); track l.id; let i = $index) {
                <li class="fila" [attr.aria-label]="'Línea ' + (i + 1)">
                  <h-campo class="en-fila larga" etiqueta="Descripción" lista="lista-productos" [maximo]="250" [valor]="l.descripcion" (valorChange)="describir(l.id, $event)" [error]="error(i, 'descripcion')" />
                  <h-campo class="en-fila" etiqueta="Cantidad" [decimal]="true" [valor]="l.cantidad" (valorChange)="cambiar(l.id, { cantidad: $event })" [error]="error(i, 'cantidad')" />
                  <h-campo class="en-fila" etiqueta="Precio sin IVA" [decimal]="true" [valor]="l.precio" (valorChange)="cambiar(l.id, { precio: $event })" [error]="error(i, 'precio')" />
                  <h-campo class="en-fila" etiqueta="Descuento %" [decimal]="true" [valor]="l.descuento" (valorChange)="cambiar(l.id, { descuento: $event })" [error]="error(i, 'descuento')" />
                  <h-campo class="en-fila" etiqueta="IVA" [opciones]="ivas()" [valor]="l.tipoIva" (valorChange)="cambiar(l.id, { tipoIva: $event })" [error]="error(i, 'tipoIva')" />
                  <p class="importe suma"><span class="movil suave">Importe</span> {{ importes()[i] ? euros(importes()[i]!) : '–' }}</p>
                  <button type="button" class="boton discreto quitar" (click)="quitar(l.id)" [attr.aria-label]="'Quitar la línea ' + (i + 1)">
                    <span class="movil">Quitar</span><span class="equis" aria-hidden="true">✕</span>
                  </button>
                </li>
              }
            </ol>
            @if (form.errores()['lineas']) { <p class="nota mal" role="alert">{{ form.errores()['lineas'] }}</p> }
            <button type="button" class="boton" #botonLinea (click)="anadir()">Añadir línea</button>
          </section>
        </div>

        <aside aria-label="Totales" role="region">
          @if (totales(); as t) {
            <dl class="desglose">
              @for (d of t.desgloses; track d.tipoIva) {
                <dt>Base al {{ porcentaje(d.tipoIva) }}</dt><dd>{{ euros(d.base) }}</dd>
                <dt>IVA al {{ porcentaje(d.tipoIva) }}</dt><dd>{{ euros(d.cuota) }}</dd>
              }
              @if (retencion() !== '0' && llevaCliente()) {
                <dt>Total factura</dt><dd>{{ euros(t.total) }}</dd>
                <dt>Retención, {{ porcentaje(retencion()) }}</dt><dd>{{ menos(t.retencion) }}</dd>
              }
            </dl>
          }
          <div class="cierre">
            <p class="total"><span>{{ retencion() === '0' || !llevaCliente() ? 'Total' : 'A pagar' }}</span><strong>{{ totales() ? euros(totales()!.aPagar) : '–' }}</strong></p>
            <button class="boton principal" [disabled]="form.enviando()">Emitir factura</button>
          </div>
          <div class="otras">
            <button type="button" class="boton" [disabled]="form.enviando()" (click)="guardar()">Guardar borrador</button>
            <button type="button" class="boton" (click)="previa.abrir()">Vista previa</button>
          </div>
        </aside>
      </form>

      <h-dialogo #ventana titulo="Nuevo cliente" (cerrado)="creandoCliente.set(false)">
        @if (creandoCliente()) { <h-formulario-cliente [escrito]="escrito()" [alGuardar]="clienteCreado" (cancelado)="ventana.cerrar()" /> }
      </h-dialogo>

      <h-dialogo #previa titulo="Vista previa" [ancha]="true">
        <h-hoja-factura [factura]="hoja()" />
        <div class="botones"><button type="button" class="boton" (click)="previa.cerrar()">Seguir escribiendo</button></div>
      </h-dialogo>

      <h-dialogo #emision titulo="¿Emitir esta factura?" [fallo]="form.fallo()" (cerrado)="form.marcar(form.errores())">
        <dl class="datos">
          <dt>Tipo</dt><dd>{{ nombreFactura[tipo()] }}</dd>
          <dt>Cliente</dt><dd>{{ llevaCliente() ? cliente()?.nombre : 'Sin cliente' }}</dd>
          <dt>{{ retencion() === '0' || !llevaCliente() ? 'Total' : 'A pagar' }}</dt><dd><strong>{{ euros(totales()?.aPagar ?? '') }}</strong></dd>
        </dl>
        <p class="explica">Recibirá su número y la fecha de hoy, y dejará un registro en la cadena. Después no se puede cambiar ni borrar: solo rectificar o anular.</p>
        <div class="botones">
          <button type="button" class="boton principal" [disabled]="form.enviando()" (click)="confirmar()">Confirmar y emitir</button>
          <button type="button" class="boton" (click)="emision.cerrar()">Volver</button>
        </div>
      </h-dialogo>
    }
  `,
  styles: `
    form { display: grid; grid-template-columns: minmax(0, 1fr); gap: var(--e6) var(--e10); }
    .principal { display: grid; grid-template-columns: minmax(0, 1fr); gap: var(--e8); align-content: start; }
    button.principal { display: inline-flex; }
    .aqui { font: var(--letra-12); }
    .casillas { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 12rem), 1fr)); gap: var(--e4); }
    summary { display: inline-flex; align-items: center; min-height: var(--alto); width: fit-content; color: var(--accion); cursor: pointer; }
    summary::before { content: '›'; content: '›' / ''; width: 1rem; font-size: 1.25rem; transition: rotate var(--tiempo); }
    [open] > summary::before { rotate: 90deg; }
    .fila { display: grid; grid-template-columns: 1fr 1fr; gap: var(--e3); }
    li.fila { padding: var(--e4) 0; border-bottom: 1px solid var(--linea); }
    .larga { grid-column: 1 / -1; }
    .titulos, .equis { display: none; }
    .suma { align-self: center; font-weight: 600; }
    .quitar { justify-self: end; }
    ol { margin-bottom: var(--e4); border-top: 1px solid var(--texto); }
    #titulo-lineas { margin-bottom: var(--e2); }
    .nota { margin-bottom: var(--e4); }
    strong { font-weight: 600; }
    .explica { margin-top: var(--e3); }

    aside { display: contents; }
    .desglose { display: grid; grid-template-columns: 1fr max-content; gap: var(--e1) var(--e4); }
    .desglose dt { color: var(--texto-2); }
    .desglose dd { text-align: right; }
    .otras { display: grid; grid-template-columns: 1fr 1fr; gap: var(--e2); }
    /* En el móvil, el total y «Emitir» no se pierden de vista. */
    .cierre { position: sticky; z-index: 3; bottom: 0; order: 1; display: flex; align-items: center; justify-content: space-between; gap: var(--e4); margin-inline: calc(-1 * var(--e4)); padding: var(--e3) var(--e4); border-top: 1px solid var(--linea); background: var(--superficie); }
    .total { display: grid; }
    .total span { color: var(--texto-2); font: 500 var(--letra-12); }
    .total strong { font: 600 var(--letra-20); white-space: nowrap; }
    @media (min-width: 64rem) {
      .fila { grid-template-columns: minmax(10rem, 1fr) 5.5rem 7rem 4.5rem 5.25rem 7rem var(--alto); gap: var(--e2); }
      li.fila { padding: var(--e2) 0; }
      .larga { grid-column: auto; }
      ol { border-top: 0; }
      .titulos { display: grid; padding-bottom: var(--e1); border-bottom: 1px solid var(--texto); color: var(--texto-2); font: 500 var(--letra-12); }
      .suma { align-self: start; line-height: var(--alto); }
      .quitar { align-self: start; }
      .movil { display: none; }
      .equis { display: inline; }
      .casillas { grid-template-columns: 2fr 1fr 1fr; }
      .cliente { grid-column: 1; }
    }
    @media (min-width: 72rem) {
      form { grid-template-columns: minmax(0, 1fr) 17rem; }
      aside { position: sticky; top: var(--e6); display: grid; align-self: start; gap: var(--e4); padding-left: var(--e6); border-left: 1px solid var(--linea); }
      .cierre { position: static; order: 0; display: grid; justify-content: stretch; margin: 0; padding: var(--e4) 0 0; }
      .total strong { font: 600 var(--letra-32); }
      .otras { grid-template-columns: 1fr; }
    }
  `,
})
export class EditorFactura {
  private readonly api = inject(Api);
  private readonly sesion = inject(Sesion);
  private readonly avisos = inject(Avisos);
  private readonly router = inject(Router);
  private readonly inyector = inject(Injector);
  private readonly elemento = inject<ElementRef<HTMLElement>>(ElementRef).nativeElement;
  protected readonly form = formulario();

  /** El borrador que se cambia. Sin él, es una factura nueva. */
  readonly facturaId = input<string>();
  /** La factura que se duplica: rellena una nueva con sus datos. */
  readonly copia = input<string>();
  /** El cliente con el que empieza una nueva. */
  readonly clienteId = input<string>();

  protected readonly original = leer<Factura>(() => (this.facturaId() ? this.api.ruta(`/facturas/${this.facturaId()}`) : undefined));
  protected readonly rectificada = computed(() => this.original.datos()?.rectifica ?? null);
  private readonly corregida = leer<Factura>(() => (this.rectificada() ? this.api.ruta(`/facturas/${this.rectificada()?.id}`) : undefined));
  private readonly modelo = leer<Factura>(() => (this.copia() ? this.api.ruta(`/facturas/${this.copia()}`) : undefined));
  private readonly suCliente = leer<Cliente>(() => (this.clienteId() ? this.api.ruta(`/clientes/${this.clienteId()}`) : undefined));
  /** El borrador tal como quedó la última vez que se guardó desde aquí. */
  private readonly guardada = signal<Factura | null>(null);
  private readonly borrador = computed(() => this.guardada() ?? this.original.datos());
  private readonly series = leer<Serie[]>(() => this.api.ruta('/series'));

  protected readonly tipo = signal<TipoFactura>('F1');
  protected readonly serieId = signal('');
  protected readonly cliente = signal<ClienteElegido | null>(null);
  protected readonly fechaOperacion = signal('');
  protected readonly retencion = signal('0');
  protected readonly motivo = signal('');
  protected readonly diasPago = signal('30');
  protected readonly lineas = signal<LineaEditable[]>([]);
  protected readonly listo = signal(false);
  protected readonly creandoCliente = signal(false);
  protected readonly escrito = signal('');
  private siguiente = 0;
  /** Lo que espera a que estén los totales. */
  private cuandoSume: (() => void) | null = null;

  private readonly descripcionActiva = signal('');
  protected readonly productos = leer<Pagina<Producto>>(() =>
    this.api.ruta(`/productos?${new URLSearchParams({ texto: this.descripcionActiva().trim(), size: '20' })}`),
  );
  private readonly tiposIva = leer<TipoIva[]>(() => this.api.ruta('/tipos-iva' + (this.fechaOperacion() ? `?dia=${this.fechaOperacion()}` : '')));

  protected readonly llevaCliente = computed(() => this.tipo() !== 'F2' && this.tipo() !== 'R5');
  protected readonly seriesPosibles = computed(() =>
    (this.series.datos() ?? []).filter((s) => SERIES[this.tipo()].includes(s.tipo))
      .sort((a, b) => Number(a.tipo === 'PRUEBAS') - Number(b.tipo === 'PRUEBAS')) // la de pruebas, nunca por defecto
      .map((s) => ({ valor: s.id, texto: s.tipo === 'PRUEBAS' ? `${s.codigo} (de pruebas)` : s.codigo })),
  );
  protected readonly ivas = computed(() => {
    const deLaCorregida = this.corregida.datos()?.totales.desgloses.map((d) => d.tipoIva);
    const tipos = deLaCorregida ?? (this.rectificada() ? [] : (this.tiposIva.datos() ?? []).map((t) => t.porcentaje));
    return [...tipos].sort((a, b) => Number(b) - Number(a)).map((t) => ({ valor: sinCeros(t), texto: porcentaje(t) }));
  });
  protected readonly retenciones = [
    { valor: '0', texto: 'Sin retención' }, { valor: '15', texto: '15 %' }, { valor: '7', texto: '7 %, inicio de actividad' },
  ];
  protected readonly plazos = computed(() => {
    const dias = [0, 15, 30, 60, 90];
    const suyo = this.original.datos()?.diasPago;
    if (suyo != null && !dias.includes(suyo)) dias.push(suyo);
    return [{ valor: '', texto: 'Sin vencimiento' }, ...dias.sort((a, b) => a - b).map((d) => ({ valor: String(d), texto: d ? `A ${d} días` : 'Al contado' }))];
  });
  protected readonly vencera = computed(() => (Number(this.diasPago()) > 0 ? `Si la emites hoy, vence el ${fecha(sumarDias(hoy(), Number(this.diasPago())))}` : undefined));
  protected readonly nombreFactura = NOMBRE_FACTURA;
  protected readonly porcentaje = porcentaje;
  protected readonly euros = euros;
  protected readonly menos = menos;
  protected readonly salida = computed(() => ['/e', this.sesion.empresaId(), 'facturas', ...(this.facturaId() ? [this.facturaId()] : [])]);

  /** Las líneas que ya se pueden calcular, con su posición. Las cuentas las hace el servidor (ADR-006). */
  private readonly calculables = signal<{ posiciones: number[]; lineas: LineaCalculable[] }>({ posiciones: [], lineas: [] });
  private readonly cuenta = leer<Totales>(() =>
    this.listo() ? { url: this.api.ruta('/facturas/calcular'), method: 'POST', body: { retencion: this.llevaCliente() ? this.retencion() : '0', lineas: this.calculables().lineas } } : undefined,
  );
  protected readonly totales = this.cuenta.datos;
  protected readonly importes = computed(() => {
    const porPosicion: Record<number, string> = {};
    this.calculables().posiciones.forEach((posicion, i) => (porPosicion[posicion] = this.totales()?.lineas[i] ?? ''));
    return porPosicion;
  });

  protected readonly hoja = computed<DatosDeHoja>(() => {
    const cliente = this.llevaCliente() ? this.cliente() : null;
    return {
      tipo: this.tipo(), serie: '', numero: null, fechaExpedicion: null, vencimiento: null, emisor: null, cliente, fechaOperacion: this.fechaOperacion() || null,
      diasPago: this.rectificada() || this.diasPago() === '' ? null : Number(this.diasPago()), retencion: this.llevaCliente() ? this.retencion() : '0',
      lineas: this.calculables().posiciones.map((posicion, i) => ({ descripcion: this.lineas()[posicion]?.descripcion || 'Sin descripción', ...this.calculables().lineas[i], importe: this.importes()[posicion] || '0.00' })),
      totales: this.totales() ?? { lineas: [], desgloses: [], base: '0.00', cuota: '0.00', total: '0.00', retencion: '0.00', aPagar: '0.00' },
    };
  });

  private readonly estado = computed(() =>
    JSON.stringify([this.tipo(), this.serieId(), this.cliente(), this.fechaOperacion(), this.retencion(), this.motivo(), this.lineas(), this.diasPago()]),
  );
  private inicial = '';
  private apartado = '';
  protected readonly guardadoAqui = signal('');

  private readonly ventana = viewChild<Dialogo>('ventana');
  private readonly emision = viewChild<Dialogo>('emision');
  private readonly buscador = viewChild(ElegirCliente);
  private readonly botonLinea = viewChild<ElementRef<HTMLButtonElement>>('botonLinea');

  constructor() {
    // Se rellena una sola vez, cuando ya están las series y el borrador.
    const relleno = effect(() => {
      const factura = this.original.datos();
      const [modelo, cliente] = [this.modelo.datos(), this.suCliente.datos()];
      // Si lo que se copia no se puede leer, se empieza de cero.
      if (!this.series.datos() || (this.facturaId() && !factura) || (this.copia() && !modelo && !this.modelo.error()) || (this.clienteId() && !cliente && !this.suCliente.error())) return;
      untracked(() => (factura ? this.rellenar(factura) : this.empezar(modelo, cliente)));
      relleno.destroy();
    });
    effect(() => {
      if (!this.totales() || !this.emision() || !this.cuandoSume) return;
      this.cuandoSume();
      this.cuandoSume = null;
    });
    effect((alLimpiar) => {
      const lineas = this.lineas();
      const espera = setTimeout(() => this.preparar(lineas), 200);
      alLimpiar(() => clearTimeout(espera));
    });
    effect((alLimpiar) => {
      this.estado();
      const espera = setTimeout(() => this.apartar(), 800);
      alLimpiar(() => clearTimeout(espera));
    });
    const alSalir = () => this.apartar();
    addEventListener('pagehide', alSalir);
    inject(DestroyRef).onDestroy(() => {
      removeEventListener('pagehide', alSalir);
      this.apartar();
    });
  }

  protected cambiarTipo(tipo: TipoFactura): void {
    this.tipo.set(tipo);
    this.serieId.set(this.seriesPosibles()[0]?.valor ?? '');
    if (tipo === 'F2') this.retencion.set('0');
    this.diasPago.set(tipo === 'F2' ? '0' : '30');
  }

  protected cambiar(id: number, cambios: Partial<LineaEditable>): void {
    this.lineas.update((lineas) => lineas.map((l) => (l.id === id ? { ...l, ...cambios } : l)));
  }

  /** Si lo escrito es un producto del catálogo, trae su precio y su IVA. */
  protected describir(id: number, descripcion: string): void {
    this.descripcionActiva.set(descripcion);
    const producto = this.productos.datos()?.elementos.find((p) => p.nombre === descripcion);
    const tipo = this.tiposIva.datos()?.find((t) => t.clase === producto?.claseIva);
    const delCatalogo = producto && !this.rectificada() ? { precio: aTexto(producto.precio), ...(tipo && { tipoIva: sinCeros(tipo.porcentaje) }) } : {};
    this.cambiar(id, { descripcion, ...delCatalogo });
  }

  protected anadir(): void {
    this.lineas.update((lineas) => [...lineas, this.vacia()]);
    this.descripcionActiva.set('');
    afterNextRender(() => this.elemento.querySelector<HTMLInputElement>('li.fila:last-child input')?.focus(), { injector: this.inyector });
  }

  protected quitar(id: number): void {
    this.lineas.update((lineas) => lineas.filter((l) => l.id !== id));
    this.form.marcar({});
    this.botonLinea()?.nativeElement.focus();
  }

  protected error(linea: number, campo: string): string | undefined {
    return this.form.errores()[`lineas[${linea}].${campo}`];
  }

  protected abrirCliente(escrito: string): void {
    this.escrito.set(escrito);
    this.creandoCliente.set(true);
    this.ventana()?.abrir();
  }

  protected readonly clienteCreado = (cliente: Cliente): void => {
    this.cliente.set(elegidoDe(cliente));
    this.ventana()?.cerrar();
    this.avisos.bien(`Guardado: ${cliente.nombre}`);
  };

  protected guardar(): Promise<void> | void {
    const errores = this.revisar();
    if (Object.keys(errores).length) return this.form.marcar(errores);
    return this.form.enviar(async () => {
      const { id } = await this.enviarBorrador();
      this.avisos.bien('Borrador guardado');
      await this.router.navigate(['/e', this.sesion.empresaId(), 'facturas', id]);
    });
  }

  /** Guarda el borrador y pide la única confirmación. Una factura nueva sigue en su propia dirección, ya como borrador. */
  protected emitir(): Promise<void> | void {
    const errores = this.revisar();
    if (this.llevaCliente() && !this.cliente()) errores['clienteId'] ??= 'Elige el cliente, o crea uno nuevo';
    if (Object.keys(errores).length) return this.form.marcar(errores);
    return this.form.enviar(async () => {
      const nueva = !this.borrador();
      const { id } = await this.enviarBorrador();
      if (nueva) await this.router.navigate(['/e', this.sesion.empresaId(), 'facturas', id, 'editar'], { replaceUrl: true, state: { emitir: true } });
      else this.emision()?.abrir();
    });
  }

  protected async confirmar(): Promise<void> {
    const { id, version } = this.borrador()!;
    await this.form.enviar(async () => {
      const emitida = await this.api.crear<FacturaResumen>(`/facturas/${id}/emitir`, { version });
      this.avisos.bien(`Emitida con el número ${emitida.numero}`);
      await this.router.navigate(['/e', this.sesion.empresaId(), 'facturas', id]);
    });
    const motivos = Object.values(this.form.errores());
    if (motivos.length) {
      this.emision()?.cerrar();
      this.avisos.mal(`No se ha emitido. ${motivos.join('. ')}`);
    }
  }

  private async enviarBorrador(): Promise<Factura> {
    const antes = this.borrador();
    if (antes && this.estado() === this.inicial) return antes;
    const datos = {
      tipo: this.tipo(), serieId: this.serieId() || null, clienteId: this.llevaCliente() ? (this.cliente()?.id ?? null) : null, fechaOperacion: this.fechaOperacion() || null,
      retencion: this.llevaCliente() ? this.retencion() : '0', motivo: this.motivo() || null, diasPago: this.rectificada() || this.diasPago() === '' ? null : Number(this.diasPago()), version: antes?.version,
      lineas: this.lineas().map((l) => ({
        descripcion: l.descripcion, cantidad: aDecimal(l.cantidad), precio: aDecimal(l.precio), descuento: aDecimal(l.descuento), tipoIva: l.tipoIva,
      })),
    };
    const guardada = antes ? await this.api.cambiar<Factura>(`/facturas/${antes.id}`, datos) : await this.api.crear<Factura>('/facturas', datos);
    this.guardada.set(guardada);
    this.inicial = this.estado();
    this.apartar();
    return guardada;
  }

  /** Lo que solo puede ver la interfaz. Las reglas de la factura las comprueba el servidor. */
  private revisar(): Errores {
    const errores: Errores = {};
    if (this.llevaCliente() && !this.cliente() && this.buscador()?.texto().trim()) {
      errores['clienteId'] = 'Elige un cliente de la lista, o crea uno nuevo';
    }
    this.lineas().forEach((l, i) => {
      if (!l.descripcion.trim()) errores[`lineas[${i}].descripcion`] = 'Escribe la descripción';
      for (const [campo, falta] of Object.entries(NUMEROS)) {
        const valor = l[campo as keyof typeof NUMEROS];
        if (aDecimal(valor) === null) errores[`lineas[${i}].${campo}`] = valor.trim() ? 'No es un número' : falta;
      }
    });
    return errores;
  }

  private empezar(modelo?: Factura, cliente?: Cliente): void {
    if (modelo) this.copiar(modelo);
    if (!this.seriesPosibles().some((s) => s.valor === this.serieId())) this.serieId.set(this.seriesPosibles()[0]?.valor ?? '');
    if (cliente) this.cliente.set(elegidoDe(cliente));
    if (!this.lineas().length) this.lineas.set([this.vacia()]);
    this.empezado(!modelo && !cliente);
  }

  private rellenar(f: Factura): void {
    this.copiar(f);
    this.fechaOperacion.set(f.fechaOperacion ?? '');
    this.motivo.set(f.motivo ?? '');
    this.empezado(true);
    if (!history.state?.emitir) return;
    // Viene de «Emitir» en una factura nueva: ya está guardada y falta confirmar. Al recargar no se vuelve a preguntar.
    history.replaceState({ ...history.state, emitir: undefined }, '');
    this.cuandoSume = () => this.emision()?.abrir();
  }

  /** Lo que tienen en común cambiar un borrador y duplicar una factura. */
  private copiar(f: Factura): void {
    this.tipo.set(f.tipo);
    this.serieId.set(f.serieId);
    this.cliente.set(f.cliente && f.clienteId ? { id: f.clienteId, ...f.cliente } : null);
    this.retencion.set(sinCeros(f.retencion));
    this.diasPago.set(f.diasPago === null ? '' : String(f.diasPago));
    this.lineas.set(f.lineas.map((l) => ({
      id: ++this.siguiente, descripcion: l.descripcion, cantidad: aTexto(l.cantidad), precio: aTexto(l.precio), descuento: aTexto(l.descuento), tipoIva: sinCeros(l.tipoIva),
    })));
  }

  private empezado(conRecuperado: boolean): void {
    this.inicial = this.estado();
    this.apartado = ['huella', 'borrador', this.sesion.datos()?.correo, this.sesion.empresaId(), this.facturaId() ?? 'nueva'].join(' ');
    if (conRecuperado) this.recuperar();
    this.preparar(this.lineas());
    this.listo.set(true);
  }

  /** Lo que aún no está en el servidor espera en este navegador: ni recargar, ni salir, ni que caduque la sesión lo pierde. */
  private apartar(): void {
    if (!this.listo()) return;
    if (this.estado() === this.inicial) {
      localStorage.removeItem(this.apartado);
      return this.guardadoAqui.set('');
    }
    localStorage.setItem(this.apartado, JSON.stringify({ version: this.borrador()?.version, estado: this.estado() }));
    this.guardadoAqui.set(new Date().toTimeString().slice(0, 5));
  }

  private recuperar(): void {
    const guardado = localStorage.getItem(this.apartado);
    if (!guardado) return;
    const { version, estado } = JSON.parse(guardado);
    if (version !== this.original.datos()?.version) {
      localStorage.removeItem(this.apartado);
      return this.avisos.mal('Alguien ha cambiado este borrador mientras no estabas. Tus cambios sin guardar no se han recuperado.');
    }
    const antes = this.inicial;
    this.poner(estado);
    this.avisos.bien('Hemos recuperado lo que tenías sin guardar', { texto: 'Descartarlo', hacer: () => this.poner(antes) });
  }

  private poner(estado: string): void {
    const [tipo, serieId, cliente, fechaOperacion, retencion, motivo, lineas, diasPago] = JSON.parse(estado);
    this.tipo.set(tipo);
    this.serieId.set(serieId);
    this.cliente.set(cliente);
    this.buscador()?.texto.set(cliente?.nombre ?? ''); // también lo que hubiera a medio escribir
    this.fechaOperacion.set(fechaOperacion);
    this.retencion.set(retencion);
    this.motivo.set(motivo);
    this.diasPago.set(diasPago);
    this.lineas.set(lineas);
    this.siguiente = Math.max(this.siguiente, ...lineas.map((l: LineaEditable) => l.id));
  }

  private vacia(): LineaEditable {
    return { id: ++this.siguiente, descripcion: '', cantidad: '1', precio: '', descuento: '0', tipoIva: this.ivas()[0]?.valor ?? '21' };
  }

  private preparar(lineas: LineaEditable[]): void {
    const posiciones: number[] = [];
    const listas: LineaCalculable[] = [];
    lineas.forEach((l, i) => {
      const [cantidad, precio, descuento] = [aDecimal(l.cantidad), aDecimal(l.precio), aDecimal(l.descuento)];
      if (cantidad === null || precio === null || descuento === null) return;
      posiciones.push(i);
      listas.push({ cantidad, precio, descuento, tipoIva: l.tipoIva });
    });
    this.calculables.set({ posiciones, lineas: listas });
  }
}
