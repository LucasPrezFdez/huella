import { Component, DestroyRef, ElementRef, Injector, afterNextRender, computed, effect, inject, input, signal, untracked, viewChild } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Api, Errores } from '../comun/api';
import { Avisos } from '../comun/avisos';
import { Campo } from '../comun/campo';
import { Dialogo } from '../comun/dialogo';
import { aDecimal, aTexto, euros, menos, porcentaje, sinCeros } from '../comun/formato';
import { formulario } from '../comun/formulario';
import { Espera, leer } from '../comun/leer';
import { Sesion } from '../comun/sesion';
import { Cliente, Factura, Pagina, Producto, Serie, TipoFactura, TipoIva, TipoSerie, Totales } from '../comun/tipos';
import { FormularioCliente } from './formulario-cliente';

interface LineaEditable { id: number; descripcion: string; cantidad: string; precio: string; descuento: string; tipoIva: string }

const SERIES: Record<TipoFactura, TipoSerie[]> = {
  F1: ['ORDINARIA', 'PRUEBAS'], F2: ['SIMPLIFICADA', 'PRUEBAS'], R1: ['RECTIFICATIVA'], R4: ['RECTIFICATIVA'], R5: ['RECTIFICATIVA_SIMPLIFICADA'],
};
const NUMEROS = { cantidad: 'Escribe la cantidad', precio: 'Escribe el precio', descuento: 'Escribe el descuento, o 0' } as const;

const enLista = (c: { nombre: string; nif: string }) => `${c.nombre} · ${c.nif}`;

@Component({
  selector: 'h-editor-factura',
  imports: [RouterLink, Campo, Dialogo, Espera, FormularioCliente],
  template: `
    @if (facturaId()) { <h-espera [de]="original" /> }
    @if (listo()) {
      <div class="cabecera">
        <div>
          <h1>{{ facturaId() ? 'Cambiar el borrador' : 'Nueva factura' }}</h1>
          @if (rectificada(); as r) { <p>Corrige la factura {{ r.numero }} por diferencias: las cantidades en negativo abonan. Quita o cambia las líneas que no toquen.</p> }
        </div>
      </div>
      <form class="pila" novalidate [inert]="form.enviando()" (submit)="$event.preventDefault(); guardar()">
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
              <div class="cliente">
                <h-campo etiqueta="Cliente" lista="lista-clientes" ayuda="Escribe parte del nombre o del NIF y elígelo."
                  [bloqueado]="!!rectificada()" [(valor)]="clienteTexto" [error]="form.errores()['clienteId']" />
                <datalist id="lista-clientes">@for (c of clientes.datos()?.elementos; track c.id) { <option [value]="enLista(c)"></option> }</datalist>
                @if (!rectificada()) { <button type="button" class="boton discreto" (click)="abrirCliente()">Cliente nuevo</button> }
              </div>
            }
            <h-campo etiqueta="Serie" [opciones]="seriesPosibles()" [vacia]="seriesPosibles().length ? null : 'No hay ninguna'" [(valor)]="serieId" [error]="form.errores()['serieId']" />
            <h-campo etiqueta="Fecha de la operación" tipo="date" ayuda="Solo si no es la de la factura." [(valor)]="fechaOperacion" [error]="form.errores()['fechaOperacion']" />
            @if (!rectificada()) {
              <h-campo etiqueta="Plazo de pago" [opciones]="plazos()" [(valor)]="diasPago" [error]="form.errores()['diasPago']" />
            }
            @if (llevaCliente()) {
              <h-campo etiqueta="Retención de IRPF" [opciones]="retenciones" [bloqueado]="!!rectificada()" [(valor)]="retencion" [error]="form.errores()['retencion']" />
            }
          </div>
          @if (rectificada()) {
            <h-campo etiqueta="Motivo" [obligatorio]="true" [maximo]="250" [(valor)]="motivo" [error]="form.errores()['motivo']" />
          }
        </section>

        <section aria-labelledby="titulo-lineas">
          <h2 id="titulo-lineas">Líneas</h2>
          <div class="fila titulos" aria-hidden="true">
            <span>Descripción</span><span class="d">Cantidad</span><span class="d">Precio sin IVA</span><span class="d">Dto. %</span><span>IVA</span><span class="d">Importe</span><span></span>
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
                <p class="importe num"><span class="movil">Importe</span> {{ importes()[i] ? euros(importes()[i]!) : '—' }}</p>
                <button type="button" class="boton discreto quitar" (click)="quitar(l.id)" [attr.aria-label]="'Quitar la línea ' + (i + 1)">
                  <span class="movil">Quitar</span><span class="equis" aria-hidden="true">✕</span>
                </button>
              </li>
            }
          </ol>
          @if (form.errores()['lineas']) { <p class="nota mal" role="alert">{{ form.errores()['lineas'] }}</p> }
          <button type="button" class="boton" #botonLinea (click)="anadir()">Añadir línea</button>
        </section>

        <section class="pie" aria-label="Totales">
          <div class="botones">
            <button class="boton principal" [disabled]="form.enviando()">Guardar y revisar</button>
            <a class="boton" [routerLink]="salida()">Volver sin guardar</a>
          </div>
          @if (totales(); as t) {
            <dl class="num">
              <div><dt>Base</dt><dd>{{ euros(t.base) }}</dd></div>
              <div><dt>IVA</dt><dd>{{ euros(t.cuota) }}</dd></div>
              @if (retencion() !== '0') { <div><dt>Retención</dt><dd>{{ menos(t.retencion) }}</dd></div> }
              <div class="total"><dt>{{ retencion() === '0' ? 'Total' : 'A pagar' }}</dt><dd>{{ euros(t.aPagar) }}</dd></div>
            </dl>
          }
        </section>
      </form>
      <h-dialogo #ventana titulo="Nuevo cliente" (cerrado)="creandoCliente.set(false)">
        @if (creandoCliente()) { <h-formulario-cliente [alGuardar]="clienteCreado" (cancelado)="ventana.cerrar()" /> }
      </h-dialogo>
    }
  `,
  styles: `
    .opciones { width: fit-content; }
    form.pila { gap: 2.25rem; }
    .casillas { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 13rem), 1fr)); gap: 1rem; }
    .cliente { display: grid; gap: 0.25rem; align-content: start; justify-items: start; }
    .cliente h-campo { width: 100%; }
    .cliente .boton { margin-left: -0.6rem; }
    .fila { display: grid; grid-template-columns: 1fr 1fr; gap: 0.75rem; }
    li.fila { padding: 1rem 0; border-bottom: 1px solid var(--raya); }
    .larga { grid-column: 1 / -1; }
    .titulos, .equis { display: none; }
    .importe { align-self: center; font-weight: 600; }
    .quitar { justify-self: end; }
    #titulo-lineas { padding-bottom: 0.6rem; border-bottom: 2px solid var(--tinta); }
    ol { margin-bottom: 1rem; }
    .nota { margin-bottom: 1rem; }
    .pie { display: flex; flex-wrap: wrap-reverse; justify-content: space-between; align-items: center; gap: 1rem; position: sticky; z-index: 2; bottom: 0; padding: 1rem 0; border-top: 2px solid var(--tinta); background: var(--fondo); }
    dl { display: flex; flex-wrap: wrap; align-items: end; gap: 0.25rem 2rem; }
    dt { font-size: 0.875rem; font-weight: 600; font-stretch: 88%; color: var(--suave); }
    .total { font-size: 2rem; line-height: 1.1; font-weight: 700; font-stretch: 116%; letter-spacing: -0.02em; }
    .total dt { letter-spacing: 0; line-height: 1.4; }
    @media (max-width: 40rem) { .pie { position: static; } }
    @media (min-width: 64rem) {
      .casillas { grid-template-columns: repeat(3, minmax(0, 1fr)); }
      .cliente { grid-column: span 2; }
      .fila { grid-template-columns: minmax(12rem, 1fr) 6.5rem 8.5rem 5.5rem 6.5rem 8rem 2.75rem; }
      li.fila { padding: 0.5rem 0; }
      .larga { grid-column: auto; }
      .titulos { display: grid; padding: 0.6rem 0 0.1rem; font-size: 0.875rem; font-weight: 600; font-stretch: 88%; color: var(--suave); }
      .d, .importe { text-align: right; }
      .importe { align-self: start; padding-top: 0.6rem; }
      .movil { display: none; }
      .equis { display: inline; }
    }
    @media (min-width: 72rem) { .casillas { grid-template-columns: repeat(6, minmax(0, 1fr)); } }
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

  protected readonly original = leer<Factura>(() => (this.facturaId() ? this.api.ruta(`/facturas/${this.facturaId()}`) : undefined));
  protected readonly rectificada = computed(() => this.original.datos()?.rectifica ?? null);
  private readonly corregida = leer<Factura>(() => (this.rectificada() ? this.api.ruta(`/facturas/${this.rectificada()?.id}`) : undefined));
  private readonly series = leer<Serie[]>(() => this.api.ruta('/series'));

  protected readonly tipo = signal<TipoFactura>('F1');
  protected readonly serieId = signal('');
  protected readonly clienteTexto = signal('');
  protected readonly fechaOperacion = signal('');
  protected readonly retencion = signal('0');
  protected readonly motivo = signal('');
  protected readonly diasPago = signal('30');
  protected readonly lineas = signal<LineaEditable[]>([]);
  protected readonly listo = signal(false);
  protected readonly creandoCliente = signal(false);
  private siguiente = 0;

  /** Los que se han visto, por el texto con el que salen en la lista. */
  private readonly clientesVistos = new Map<string, string>();
  protected readonly clientes = leer<Pagina<Cliente>>(() =>
    this.llevaCliente() && !this.rectificada() ? this.api.ruta(`/clientes?${new URLSearchParams({ texto: this.clienteTexto().split(' · ')[0].trim(), size: '20' })}`) : undefined,
  );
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
  protected readonly enLista = enLista;
  protected readonly euros = euros;
  protected readonly menos = menos;
  protected readonly salida = computed(() => ['/e', this.sesion.empresaId(), 'facturas', ...(this.facturaId() ? [this.facturaId()] : [])]);

  /** Las líneas que ya se pueden calcular, con su posición. Las cuentas las hace el servidor (ADR-006). */
  private readonly calculables = signal<{ posiciones: number[]; lineas: unknown[] }>({ posiciones: [], lineas: [] });
  private readonly cuenta = leer<Totales>(() =>
    this.listo() ? { url: this.api.ruta('/facturas/calcular'), method: 'POST', body: { retencion: this.llevaCliente() ? this.retencion() : '0', lineas: this.calculables().lineas } } : undefined,
  );
  protected readonly totales = this.cuenta.datos;
  protected readonly importes = computed(() => {
    const porPosicion: Record<number, string> = {};
    this.calculables().posiciones.forEach((posicion, i) => (porPosicion[posicion] = this.totales()?.lineas[i] ?? ''));
    return porPosicion;
  });

  private readonly estado = computed(() =>
    JSON.stringify([this.tipo(), this.serieId(), this.clienteTexto(), this.fechaOperacion(), this.retencion(), this.motivo(), this.lineas(), this.diasPago()]),
  );
  private inicial = '';
  private apartado = '';

  private readonly ventana = viewChild<Dialogo>('ventana');
  private readonly botonLinea = viewChild<ElementRef<HTMLButtonElement>>('botonLinea');

  constructor() {
    // Se rellena una sola vez, cuando ya están las series y el borrador.
    const relleno = effect(() => {
      const factura = this.original.datos();
      if (!this.series.datos() || (this.facturaId() && !factura)) return;
      untracked(() => (factura ? this.rellenar(factura) : this.empezar()));
      relleno.destroy();
    });
    effect(() => this.clientes.datos()?.elementos.forEach((c) => this.clientesVistos.set(enLista(c), c.id)));
    effect((alLimpiar) => {
      const lineas = this.lineas();
      const espera = setTimeout(() => this.preparar(lineas), 200);
      alLimpiar(() => clearTimeout(espera));
    });
    const alSalir = (evento: BeforeUnloadEvent) => this.hayCambios() && evento.preventDefault();
    addEventListener('beforeunload', alSalir);
    inject(DestroyRef).onDestroy(() => {
      removeEventListener('beforeunload', alSalir);
      this.apartar();
    });
  }

  hayCambios(): boolean {
    // Con la sesión caducada no se puede guardar: preguntar solo estorbaría.
    return this.listo() && !!this.sesion.datos() && this.estado() !== this.inicial;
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

  protected abrirCliente(): void {
    this.creandoCliente.set(true);
    this.ventana()?.abrir();
  }

  protected readonly clienteCreado = (cliente: Cliente): void => {
    this.clientesVistos.set(enLista(cliente), cliente.id);
    this.clienteTexto.set(enLista(cliente));
    this.ventana()?.cerrar();
    this.avisos.bien(`Guardado: ${cliente.nombre}`);
  };

  protected guardar(): Promise<void> | void {
    const errores = this.revisar();
    if (Object.keys(errores).length) return this.form.marcar(errores);
    return this.form.enviar(async () => {
      const factura = this.original.datos();
      const datos = {
        tipo: this.tipo(), serieId: this.serieId() || null, clienteId: this.clienteId(), fechaOperacion: this.fechaOperacion() || null,
        retencion: this.llevaCliente() ? this.retencion() : '0', motivo: this.motivo() || null, diasPago: this.rectificada() || this.diasPago() === '' ? null : Number(this.diasPago()), version: factura?.version,
        lineas: this.lineas().map((l) => ({
          descripcion: l.descripcion, cantidad: aDecimal(l.cantidad), precio: aDecimal(l.precio), descuento: aDecimal(l.descuento), tipoIva: l.tipoIva,
        })),
      };
      const guardada = factura ? await this.api.cambiar<Factura>(`/facturas/${factura.id}`, datos) : await this.api.crear<Factura>('/facturas', datos);
      this.inicial = this.estado();
      this.avisos.bien('Borrador guardado');
      await this.router.navigate(['/e', this.sesion.empresaId(), 'facturas', guardada.id]);
    });
  }

  /** Lo que solo puede ver la interfaz. Las reglas de la factura las comprueba el servidor. */
  private revisar(): Errores {
    const errores: Errores = {};
    if (this.llevaCliente() && this.clienteTexto().trim() && !this.clienteId()) {
      errores['clienteId'] = 'Elige un cliente de la lista, o crea uno nuevo';
    }
    this.lineas().forEach((l, i) => {
      for (const [campo, falta] of Object.entries(NUMEROS)) {
        const valor = l[campo as keyof typeof NUMEROS];
        if (aDecimal(valor) === null) errores[`lineas[${i}].${campo}`] = valor.trim() ? 'No es un número' : falta;
      }
    });
    return errores;
  }

  private clienteId(): string | null {
    if (!this.llevaCliente()) return null;
    return this.rectificada() ? (this.original.datos()?.clienteId ?? null) : (this.clientesVistos.get(this.clienteTexto()) ?? null);
  }

  private empezar(): void {
    this.serieId.set(this.seriesPosibles()[0]?.valor ?? '');
    this.lineas.set([this.vacia()]);
    this.empezado();
  }

  private rellenar(f: Factura): void {
    this.tipo.set(f.tipo);
    this.serieId.set(f.serieId);
    if (f.cliente && f.clienteId) {
      this.clientesVistos.set(enLista(f.cliente), f.clienteId);
      this.clienteTexto.set(enLista(f.cliente));
    }
    this.fechaOperacion.set(f.fechaOperacion ?? '');
    this.retencion.set(sinCeros(f.retencion));
    this.motivo.set(f.motivo ?? '');
    this.diasPago.set(f.diasPago === null ? '' : String(f.diasPago));
    this.lineas.set(f.lineas.map((l) => ({
      id: ++this.siguiente, descripcion: l.descripcion, cantidad: aTexto(l.cantidad), precio: aTexto(l.precio), descuento: aTexto(l.descuento), tipoIva: sinCeros(l.tipoIva),
    })));
    this.empezado();
  }

  private empezado(): void {
    this.inicial = this.estado();
    this.recuperar();
    this.preparar(this.lineas());
    this.listo.set(true);
  }

  /** Si la sesión caduca a medias, lo escrito espera en esta pestaña a que la misma persona vuelva a entrar. */
  private apartar(): void {
    if (!this.listo() || this.sesion.datos() || this.estado() === this.inicial) return;
    sessionStorage.setItem(this.apartado, JSON.stringify({ version: this.original.datos()?.version, clienteId: this.clienteId(), estado: this.estado() }));
  }

  private recuperar(): void {
    this.apartado = ['huella', this.sesion.datos()?.correo, this.sesion.empresaId(), this.facturaId() ?? 'nueva'].join(' ');
    const guardado = sessionStorage.getItem(this.apartado);
    if (!guardado) return;
    sessionStorage.removeItem(this.apartado);
    const { version, clienteId, estado } = JSON.parse(guardado);
    if (version !== this.original.datos()?.version) {
      this.avisos.mal('Alguien ha cambiado este borrador mientras no estabas. Tus cambios sin guardar no se han recuperado.');
      return;
    }
    const [tipo, serieId, clienteTexto, fechaOperacion, retencion, motivo, lineas, diasPago] = JSON.parse(estado);
    if (clienteId) this.clientesVistos.set(clienteTexto, clienteId);
    this.tipo.set(tipo);
    this.serieId.set(serieId);
    this.clienteTexto.set(clienteTexto);
    this.fechaOperacion.set(fechaOperacion);
    this.retencion.set(retencion);
    this.motivo.set(motivo);
    this.diasPago.set(diasPago);
    this.lineas.set(lineas.map((l: LineaEditable) => ({ ...l, id: ++this.siguiente })));
    this.avisos.bien('Hemos recuperado lo que tenías sin guardar');
  }

  private vacia(): LineaEditable {
    return { id: ++this.siguiente, descripcion: '', cantidad: '1', precio: '', descuento: '0', tipoIva: this.ivas()[0]?.valor ?? '21' };
  }

  private preparar(lineas: LineaEditable[]): void {
    const posiciones: number[] = [];
    const listas: unknown[] = [];
    lineas.forEach((l, i) => {
      const [cantidad, precio, descuento] = [aDecimal(l.cantidad), aDecimal(l.precio), aDecimal(l.descuento)];
      if (cantidad === null || precio === null || descuento === null) return;
      posiciones.push(i);
      listas.push({ cantidad, precio, descuento, tipoIva: l.tipoIva });
    });
    this.calculables.set({ posiciones, lineas: listas });
  }
}
