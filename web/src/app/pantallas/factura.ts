import { Component, computed, inject, input, signal, viewChild } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Api } from '../comun/api';
import { Avisos } from '../comun/avisos';
import { Campo } from '../comun/campo';
import { Dialogo } from '../comun/dialogo';
import { DibujoHuella } from '../comun/dibujo-huella';
import { euros, fecha, menos, momento, numero, porcentaje, precio } from '../comun/formato';
import { formulario } from '../comun/formulario';
import { Espera, leer } from '../comun/leer';
import { Sesion } from '../comun/sesion';
import { Factura, FacturaResumen, NOMBRE_ESTADO, NOMBRE_FACTURA, Pagina, Registro, Serie, TipoFactura } from '../comun/tipos';
import { CobrosFactura } from './cobros-de-factura';

@Component({
  selector: 'h-factura',
  imports: [RouterLink, Campo, CobrosFactura, Dialogo, DibujoHuella, Espera],
  template: `
    <h-espera [de]="factura" />
    @if (factura.datos(); as f) {
      <p class="volver"><a routerLink="..">Todas las facturas</a></p>
      <div class="cabecera">
        <div>
          <h1>{{ f.numero ?? 'Factura sin número' }} <span class="etiqueta {{ f.estado }}">{{ nombreEstado[f.estado] }}</span></h1>
          @if (f.estado === 'BORRADOR') { <p>Es un borrador: puedes cambiarlo o descartarlo. El número lo recibe al emitirla.</p> }
          @if (f.estado === 'EMITIDA' && f.serie.startsWith('PRU')) { <p>Es de una serie de pruebas. Anúlala cuando termines: mientras no lo hagas, cuenta como las demás.</p> }
          @if (f.estado === 'ANULADA') { <p>Se expidió por error y ya no tiene efecto. Conserva su número y sus registros.</p> }
        </div>
        <div class="botones">
          @if (f.estado === 'BORRADOR' && sesion.escribe()) {
            <button type="button" class="boton peligro" (click)="descarte.abrir()">Descartar</button>
            <a class="boton" routerLink="editar">Cambiar</a>
            <button type="button" class="boton principal" (click)="emision.abrir()">Emitir</button>
          }
          @if (f.estado === 'EMITIDA' && sesion.escribe() && !f.rectificativa) {
            <button type="button" class="boton peligro" (click)="anulacion.abrir()">Anular</button>
            @if (!f.rectifica && !f.serie.startsWith('PRU')) { <button type="button" class="boton" (click)="abrirRectificacion(f)">Rectificar</button> }
          }
          @if (f.numero) { <a class="boton principal" [href]="api.ruta('/facturas/' + f.id + '/pdf')" download>Descargar PDF</a> }
        </div>
      </div>

      <div class="columnas">
        <article class="hoja {{ f.estado }}" aria-label="La factura">
          <header>
            <div>
              <h2>{{ nombreFactura[f.tipo] }}</h2>
              <p class="suave">Serie {{ f.serie }} · {{ f.tipo }}</p>
            </div>
            <dl class="datos">
              <dt>Expedida</dt><dd class="num">{{ f.fechaExpedicion ? fecha(f.fechaExpedicion) : 'Al emitirla' }}</dd>
              @if (f.fechaOperacion) { <dt>Operación</dt><dd class="num">{{ fecha(f.fechaOperacion) }}</dd> }
              @if (f.vencimiento) { <dt>Vence</dt><dd class="num">{{ fecha(f.vencimiento) }}</dd> }
              @else if (f.diasPago !== null) { <dt>Vence</dt><dd>{{ f.diasPago === 0 ? 'El mismo día' : 'A los ' + f.diasPago + ' días' }}</dd> }
            </dl>
          </header>
          <div class="partes">
            <div>
              <h3>De</h3>
              @if (f.emisor; as e) { <p><strong>{{ e.nombre }}</strong><br />NIF {{ e.nif }}<br />{{ e.direccion }}</p> }
              @else if (sesion.empresa(); as e) { <p><strong>{{ e.razonSocial }}</strong><br />NIF {{ e.nif }}</p> }
            </div>
            <div>
              <h3>Para</h3>
              @if (f.cliente; as c) { <p><strong>{{ c.nombre }}</strong><br />NIF {{ c.nif }}<br />{{ c.direccion }}</p> }
              @else if (f.tipo === 'F2' || f.tipo === 'R5') { <p class="suave">Las simplificadas van sin cliente.</p> }
              @else { <p class="nota">Falta elegir el cliente.</p> }
            </div>
          </div>
          @if (f.rectifica; as r) {
            <p class="nexo">Corrige la factura <a [routerLink]="['..', r.id]">{{ r.numero }}</a> por diferencias. Motivo: {{ f.motivo }}.</p>
          }
          @if (f.rectificativa; as r) {
            <p class="nexo">La corrige <a [routerLink]="['..', r.id]">{{ r.numero ?? 'un borrador de rectificativa' }}</a>.</p>
          }
          <div class="tabla" tabindex="0" role="region" aria-label="Líneas">
            <table>
              <thead>
                <tr><th>Descripción</th><th class="derecha solo-ancho">Cantidad</th><th class="derecha solo-ancho">Precio</th><th class="derecha solo-ancho">Dto.</th><th class="derecha solo-ancho">IVA</th><th class="derecha">Importe</th></tr>
              </thead>
              <tbody>
                @for (l of f.lineas; track $index) {
                  <tr>
                    <td class="descripcion">
                      {{ l.descripcion }}
                      <span class="solo-movil suave chico">{{ numero(l.cantidad) }} × {{ precio(l.precio) }}{{ l.descuento === '0' ? '' : ' − ' + porcentaje(l.descuento) }}, IVA {{ porcentaje(l.tipoIva) }}</span>
                    </td>
                    <td class="derecha num solo-ancho">{{ numero(l.cantidad) }}</td>
                    <td class="derecha num solo-ancho">{{ precio(l.precio) }}</td>
                    <td class="derecha num solo-ancho">{{ porcentaje(l.descuento) }}</td>
                    <td class="derecha num solo-ancho">{{ porcentaje(l.tipoIva) }}</td>
                    <td class="derecha num">{{ euros(l.importe) }}</td>
                  </tr>
                } @empty {
                  <tr><td colspan="6" class="suave">Sin líneas todavía.</td></tr>
                }
              </tbody>
            </table>
          </div>
          @if (f.estado === 'ANULADA') { <p class="sello ancha" aria-hidden="true">Anulada</p> }
          <dl class="totales num">
            @for (d of f.totales.desgloses; track d.tipoIva) {
              <dt>Base al {{ porcentaje(d.tipoIva) }}</dt><dd>{{ euros(d.base) }}</dd>
              <dt>IVA {{ porcentaje(d.tipoIva) }}</dt><dd>{{ euros(d.cuota) }}</dd>
            }
            <dt class="total">Total</dt><dd class="total">{{ euros(f.totales.total) }}</dd>
            @if (f.retencion !== '0') {
              <dt>Retención IRPF {{ porcentaje(f.retencion) }}</dt><dd>{{ menos(f.totales.retencion) }}</dd>
              <dt class="total">A pagar</dt><dd class="total">{{ euros(f.totales.aPagar) }}</dd>
            }
          </dl>
        </article>

        @if (f.numero) {
          <aside aria-label="Cobro y registros">
            @if (f.estado === 'EMITIDA' && !f.rectifica && !f.serie.startsWith('PRU')) { <h-cobros-de-factura [facturaId]="f.id" /> }
            @if (f.estado === 'EMITIDA' && f.rectifica; as r) { <p class="copia SALDADA picado">No se cobra aparte: ajusta lo pendiente de <a [routerLink]="['..', r.id]">{{ r.numero }}</a>.</p> }
            <section class="copia picado ALTA">
              <h2 id="sus-registros">Su huella</h2>
              @for (r of registros.datos()?.elementos; track r.id) {
                <div class="registro">
                  <h-dibujo-huella [huella]="r.huella" />
                  <div>
                    <p><strong>Registro {{ r.posicion }}</strong> <span class="etiqueta {{ r.tipo }}">{{ r.tipo === 'ALTA' ? 'Alta' : 'Anulación' }}</span></p>
                    <p class="suave chico num">{{ momento(r.generado) }}</p>
                  </div>
                  <p class="codigo">{{ r.huella }}</p>
                  <p class="chico"><a [href]="api.ruta('/registros/' + r.id + '/xml')" download>Descargar su XML</a></p>
                </div>
              } @empty {
                <p class="suave">Cargando…</p>
              }
              <p class="chico qr">El QR del PDF lleva a la página de cotejo de la AEAT, que no encontrará esta factura: huella no envía registros.</p>
            </section>
          </aside>
        }
      </div>

      <h-dialogo #emision [fallo]="form.fallo()" (cerrado)="form.marcar({})" titulo="¿Emitir esta factura?">
        <dl class="datos">
          <dt>Tipo</dt><dd>{{ nombreFactura[f.tipo] }}</dd>
          <dt>Cliente</dt><dd>{{ f.cliente?.nombre ?? 'Sin cliente' }}</dd>
          <dt>Total</dt><dd class="num"><strong>{{ euros(f.totales.total) }}</strong></dd>
        </dl>
        <p class="explica">Recibirá su número y la fecha de hoy, y dejará un registro en la cadena. Después no se puede cambiar ni borrar: solo rectificar o anular.</p>
        @for (e of motivos(); track e) { <p class="nota mal" role="alert">{{ e }}</p> }
        <div class="botones">
          <button type="button" class="boton principal" [disabled]="form.enviando()" (click)="emitir(f)">Emitir factura</button>
          <button type="button" class="boton" (click)="emision.cerrar()">Volver</button>
        </div>
      </h-dialogo>

      <h-dialogo #descarte [fallo]="form.fallo()" (cerrado)="form.marcar({})" titulo="¿Descartar este borrador?">
        <p class="explica">Dejará de poder emitirse. No gasta ningún número.</p>
        <div class="botones">
          <button type="button" class="boton peligro" [disabled]="form.enviando()" (click)="descartar(f)">Descartar borrador</button>
          <button type="button" class="boton" (click)="descarte.cerrar()">Volver</button>
        </div>
      </h-dialogo>

      <h-dialogo #anulacion [fallo]="form.fallo()" (cerrado)="form.marcar({})" titulo="¿Anular {{ f.numero }}?">
        <p>Anula solo si la factura se expidió por error y la venta nunca existió. No se puede deshacer.</p>
        <p class="explica">Si la venta existió y cambia el importe, por una devolución o un descuento, lo que toca es rectificarla.</p>
        <div class="botones">
          <button type="button" class="boton peligro" [disabled]="form.enviando()" (click)="anular(f)">Anular factura</button>
          <button type="button" class="boton" (click)="anulacion.cerrar()">Volver</button>
        </div>
      </h-dialogo>

      <h-dialogo #rectificacion [fallo]="form.fallo()" (cerrado)="form.marcar({})" titulo="Rectificar {{ f.numero }}">
        <form class="pila" novalidate (submit)="$event.preventDefault(); rectificar(f)">
          <p>Se crea un borrador que abona la factura entera. Antes de emitirlo puedes dejar solo lo que cambia.</p>
          @if (f.tipo === 'F1') {
            <h-campo etiqueta="Por qué" [opciones]="causas" [(valor)]="tipo" [error]="form.errores()['tipo']" />
          }
          @if (seriesPosibles().length) {
            <h-campo etiqueta="Serie" [opciones]="seriesPosibles()" [(valor)]="serieId" [error]="form.errores()['serieId']" />
          } @else {
            <p class="nota">No hay ninguna serie para este tipo de rectificativa. La crea un administrador en Ajustes.</p>
          }
          <h-campo etiqueta="Motivo" ayuda="Sale en la factura. Por ejemplo: devolución de dos unidades." [obligatorio]="true" [maximo]="250" [(valor)]="motivo" [error]="form.errores()['motivo']" />
          <div class="botones">
            <button class="boton principal" [disabled]="form.enviando() || !seriesPosibles().length">Crear rectificativa</button>
            <button type="button" class="boton" (click)="rectificacion.cerrar()">Volver</button>
          </div>
        </form>
      </h-dialogo>
    }
  `,
  styles: `
    .volver { margin-bottom: 0.75rem; }
    h1 .etiqueta { vertical-align: middle; }
    .columnas { display: grid; grid-template-columns: minmax(0, 1fr); align-items: stretch; }

    /* La hoja, y su talón al otro lado de la línea de puntos */
    .hoja { position: relative; padding: clamp(1.125rem, 3vw, 2.5rem); border: 1px solid var(--borde); min-width: 0; }
    .hoja.BORRADOR, .hoja.DESCARTADA { border-style: dashed; }
    .hoja > header { display: flex; flex-wrap: wrap; justify-content: space-between; gap: 1rem; padding-bottom: 1.25rem; border-bottom: 2px solid var(--tinta); }
    .hoja h2 { font-size: 1.625rem; font-stretch: 116%; font-weight: 700; letter-spacing: -0.02em; }
    .partes { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 15rem), 1fr)); gap: 1.25rem; margin: 1.5rem 0 2rem; overflow-wrap: anywhere; }
    h3 { font-size: 0.875rem; font-weight: 600; font-stretch: 88%; color: var(--suave); margin-bottom: 0.2rem; }
    .nexo { margin-bottom: 1.25rem; }
    .hoja th:first-child, .hoja td:first-child { padding-left: 0; }
    .hoja th:last-child, .hoja td:last-child { padding-right: 0; }
    .descripcion { min-width: 9rem; overflow-wrap: anywhere; }
    .totales { display: grid; grid-template-columns: max-content max-content; justify-content: end; gap: 0.35rem 1.75rem; margin-top: 1.5rem; text-align: right; }
    .totales dt { color: var(--suave); }
    .totales .total { font-size: 1.5rem; line-height: 1.3; font-weight: 700; font-stretch: 108%; color: var(--tinta); }
    .sello { position: absolute; margin: 2.25rem 0 0 2rem; padding: 0.1em 0.35em; border: 5px solid; color: var(--error); font-size: clamp(1.5rem, 4vw, 2.75rem); line-height: 1.15; rotate: -8deg; pointer-events: none; }

    aside { display: grid; }
    aside h2 { margin-bottom: 0.875rem; }
    .registro h-dibujo-huella { width: 11.5rem; margin-bottom: 1.25rem; }
    .registro:has(+ .registro) h-dibujo-huella, .registro + .registro h-dibujo-huella { width: 7rem; }
    .registro + .registro { margin-top: 1.5rem; padding-top: 1.5rem; border-top: 1px solid var(--borde); }
    /* Las 64 cifras, en cuatro renglones de 16 */
    .registro .codigo { width: 16ch; margin: 0.75rem 0; font-size: 1.25rem; line-height: 1.3; }
    .qr { margin-top: 1.5rem; padding-top: 1rem; border-top: 1px solid var(--borde); }
    .explica { margin: 0.9rem 0 1.25rem; }
    h-dialogo .nota { margin-bottom: 1rem; }
    @media (max-width: 40rem) { .sello { position: static; width: fit-content; margin: 2rem auto; } }
    @media (max-width: 71.99rem) { aside { grid-template-columns: repeat(auto-fit, minmax(min(100%, 18rem), 1fr)); } .columnas:has(aside) .hoja { border-bottom: 0; } }
    @media (min-width: 72rem) {
      .columnas:has(aside) { grid-template-columns: minmax(0, 1fr) 19rem; }
      .columnas:has(aside) .hoja { border-right: 0; }
      aside { position: relative; display: flex; flex-direction: column; }
      aside > section { flex: 1; }
      aside::before { content: ''; position: absolute; z-index: 1; inset: 0 auto 0 -4px; width: 8px; background: var(--puntos) 0 0 / 8px 10px repeat-y; }
    }
  `,
})
export class VerFactura {
  protected readonly api = inject(Api);
  protected readonly sesion = inject(Sesion);
  private readonly avisos = inject(Avisos);
  private readonly router = inject(Router);
  protected readonly form = formulario();

  readonly facturaId = input.required<string>();

  protected readonly factura = leer<Factura>(() => this.api.ruta(`/facturas/${this.facturaId()}`));
  protected readonly registros = leer<Pagina<Registro>>(() =>
    this.factura.datos()?.numero ? this.api.ruta(`/registros?facturaId=${this.factura.datos()?.id}`) : undefined,
  );
  private readonly series = leer<Serie[]>(() => this.api.ruta('/series'));

  protected readonly nombreEstado = NOMBRE_ESTADO;
  protected readonly nombreFactura = NOMBRE_FACTURA;
  protected readonly euros = euros;
  protected readonly fecha = fecha;
  protected readonly momento = momento;
  protected readonly menos = menos;
  protected readonly numero = numero;
  protected readonly precio = precio;
  protected readonly porcentaje = porcentaje;

  protected readonly causas = [
    { valor: 'R1', texto: 'Devolución, descuento o importe mal calculado' },
    { valor: 'R4', texto: 'Otra causa' },
  ];
  protected readonly tipo = signal('R1');
  protected readonly serieId = signal('');
  protected readonly motivo = signal('');
  protected readonly motivos = computed(() => Object.values(this.form.errores()));
  protected readonly seriesPosibles = computed(() => {
    const buscada = this.factura.datos()?.tipo === 'F2' ? 'RECTIFICATIVA_SIMPLIFICADA' : 'RECTIFICATIVA';
    return (this.series.datos() ?? []).filter((s) => s.tipo === buscada).map((s) => ({ valor: s.id, texto: s.codigo }));
  });

  private readonly emision = viewChild<Dialogo>('emision');
  private readonly anulacion = viewChild<Dialogo>('anulacion');
  private readonly rectificacion = viewChild<Dialogo>('rectificacion');

  protected emitir(f: Factura): Promise<void> {
    return this.form.enviar(async () => {
      const emitida = await this.api.crear<FacturaResumen>(`/facturas/${f.id}/emitir`, { version: f.version });
      this.emision()?.cerrar();
      this.avisos.bien(`Emitida con el número ${emitida.numero}`);
      this.factura.repetir();
    });
  }

  protected descartar(f: Factura): Promise<void> {
    return this.form.enviar(async () => {
      await this.api.crear(`/facturas/${f.id}/descartar`, { version: f.version });
      this.avisos.bien('Borrador descartado');
      await this.router.navigate(['/e', this.sesion.empresaId(), 'facturas']);
    });
  }

  protected anular(f: Factura): Promise<void> {
    return this.form.enviar(async () => {
      await this.api.crear(`/facturas/${f.id}/anular`);
      this.anulacion()?.cerrar();
      this.avisos.bien(`${f.numero} está anulada`);
      this.factura.repetir();
      this.registros.repetir();
    });
  }

  protected abrirRectificacion(f: Factura): void {
    this.tipo.set(f.tipo === 'F2' ? 'R5' : 'R1');
    this.serieId.set(this.seriesPosibles()[0]?.valor ?? '');
    this.motivo.set('');
    this.form.marcar({});
    this.rectificacion()?.abrir();
  }

  protected rectificar(f: Factura): Promise<void> {
    return this.form.enviar(async () => {
      const nueva = await this.api.crear<Factura>(`/facturas/${f.id}/rectificar`, {
        tipo: this.tipo() as TipoFactura, serieId: this.serieId(), motivo: this.motivo(),
      });
      this.rectificacion()?.cerrar();
      await this.router.navigate(['/e', this.sesion.empresaId(), 'facturas', nueva.id, 'editar']);
    });
  }
}
