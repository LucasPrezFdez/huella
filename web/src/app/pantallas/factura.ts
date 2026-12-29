import { Component, computed, inject, input, signal, viewChild } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Api } from '../comun/api';
import { Avisos } from '../comun/avisos';
import { Campo } from '../comun/campo';
import { Dialogo } from '../comun/dialogo';
import { DibujoHuella } from '../comun/dibujo-huella';
import { euros, instante, momento, numero } from '../comun/formato';
import { formulario } from '../comun/formulario';
import { Espera, leer } from '../comun/leer';
import { Sesion } from '../comun/sesion';
import { Evento, Factura, FacturaResumen, NOMBRE_ESTADO, NOMBRE_FACTURA, Pagina, Registro, Serie, TipoFactura } from '../comun/tipos';
import { CobrosFactura } from './cobros-de-factura';
import { HojaFactura } from './hoja-factura';

@Component({
  selector: 'h-factura',
  imports: [RouterLink, Campo, CobrosFactura, Dialogo, DibujoHuella, Espera, HojaFactura],
  template: `
    <p class="volver"><a routerLink="..">‹ Facturas</a></p>
    <h-espera [de]="factura" />
    @if (factura.datos(); as f) {
      <div class="cabecera">
        <div>
          <h1>{{ f.numero ?? 'Factura sin número' }} @if (f.estado !== 'EMITIDA') { <span class="etiqueta {{ f.estado }}">{{ nombreEstado[f.estado] }}</span> }</h1>
          <p>{{ f.cliente?.nombre ?? 'Sin cliente' }} · {{ euros(f.totales.total) }}</p>
        </div>
        <div class="botones">
          @if (f.estado === 'BORRADOR' && sesion.escribe()) {
            <button type="button" class="boton principal al-pulgar" (click)="emision.abrir()">Emitir factura</button>
            <a class="boton" routerLink="editar">Cambiar</a>
          }
          @if (f.numero) { <a class="boton" [href]="api.ruta('/facturas/' + f.id + '/pdf')" download>Descargar PDF</a> }
          @if (sesion.escribe() && !f.rectifica) { <a class="boton" routerLink="../nueva" [queryParams]="{ copia: f.id }">Duplicar</a> }
          @if (f.estado === 'EMITIDA' && sesion.escribe() && !f.rectificativa) {
            @if (!f.rectifica && !f.serie.startsWith('PRU')) { <button type="button" class="boton" (click)="abrirRectificacion(f)">Rectificar</button> }
            <button type="button" class="boton discreto peligro" (click)="anulacion.abrir()">Anular</button>
          }
          @if (f.estado === 'BORRADOR' && sesion.escribe()) { <button type="button" class="boton discreto peligro" (click)="descarte.abrir()">Descartar</button> }
        </div>
      </div>

      @if (f.estado === 'BORRADOR') { <p class="nota gris">Es un borrador: puedes cambiarlo o descartarlo. El número lo recibe al emitirla.</p> }
      @if (f.estado === 'ANULADA') { <p class="nota gris">Se expidió por error y ya no tiene efecto. Conserva su número y sus registros.</p> }
      @if (f.estado === 'EMITIDA' && f.serie.startsWith('PRU')) { <p class="nota">Es de una serie de pruebas. Anúlala cuando termines: mientras no lo hagas, cuenta como las demás.</p> }
      @if (f.rectifica; as r) {
        <p class="nota gris"><span>Corrige la factura <a [routerLink]="['..', r.id]">{{ r.numero }}</a> por diferencias. Motivo: {{ f.motivo }}. No se cobra aparte: ajusta lo pendiente de ella.</span></p>
      }
      @if (f.rectificativa; as r) {
        <p class="nota gris"><span>La corrige <a [routerLink]="['..', r.id]">{{ r.numero ?? 'un borrador de rectificativa' }}</a>.</span></p>
      }
      @if (f.estado === 'EMITIDA' && !f.rectifica && !f.serie.startsWith('PRU')) {
        <h-cobros-de-factura [facturaId]="f.id" [numero]="f.numero!" (cambiado)="historial.repetir()" />
      }

      <div class="columnas" [class.sola]="!f.numero">
        <article aria-label="La factura"><h-hoja-factura [factura]="f" /></article>
        @if (f.numero) {
          <aside>
            <section aria-labelledby="historial">
              <h2 id="historial">Historial</h2>
              <h-espera [de]="historial" />
              <ol>
                @for (e of historial.datos()?.elementos; track e.id) {
                  <li><p>{{ e.accion }}{{ detalle(e.detalle, f.numero) }}</p><p class="chico suave">{{ instante(e.cuando) }}<br />{{ e.usuario }}</p></li>
                }
              </ol>
            </section>
            <section aria-labelledby="sus-registros">
              <h2 id="sus-registros">Registro de facturación</h2>
              @for (r of registros.datos()?.elementos; track r.id) {
                <div class="registro">
                  <h-dibujo-huella [huella]="r.huella" />
                  <div>
                    <p>{{ r.tipo === 'ALTA' ? 'Alta' : 'Anulación' }}, número {{ r.posicion }} de la cadena</p>
                    <p class="chico suave">{{ momento(r.generado) }}</p>
                    <a class="chico" [href]="api.ruta('/registros/' + r.id + '/xml')" download>Descargar su XML</a>
                  </div>
                  <p class="codigo suave">{{ r.huella }}</p>
                </div>
              }
              <p class="chico suave">El QR del PDF lleva a la página de cotejo de la AEAT, que no encontrará esta factura: huella no envía registros.</p>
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
          <button type="button" class="boton principal" [disabled]="form.enviando()" (click)="emitir(f)">Confirmar y emitir</button>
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
    h1 { overflow-wrap: anywhere; }
    h1 .etiqueta { vertical-align: middle; }
    .nota { margin-bottom: var(--e6); }
    .nota.gris { background: var(--fondo); color: var(--texto); }
    .columnas { display: grid; grid-template-columns: minmax(0, 1fr); gap: var(--e10); }
    .sola { max-width: 60rem; }
    aside { display: grid; align-content: start; grid-template-columns: repeat(auto-fit, minmax(min(100%, 16rem), 1fr)); gap: var(--e8); }
    aside h2 { margin-bottom: var(--e2); }
    li { padding: var(--e2) 0; border-top: 1px solid var(--linea); overflow-wrap: anywhere; }
    .registro { display: grid; grid-template-columns: 2.5rem minmax(0, 1fr); gap: var(--e2) var(--e3); margin-bottom: var(--e4); padding-top: var(--e3); border-top: 1px solid var(--linea); }
    .registro h-dibujo-huella { width: 2.5rem; }
    .registro .codigo { grid-column: 1 / -1; }
    .explica { margin-top: var(--e3); }
    h-dialogo .nota { margin: var(--e4) 0 0; }
    @media (min-width: 64rem) { .columnas:not(.sola) { grid-template-columns: minmax(0, 1fr) 17rem; } aside { grid-template-columns: minmax(0, 1fr); } }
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
  protected readonly historial = leer<Pagina<Evento>>(() => {
    const numero = this.factura.datos()?.numero;
    return numero ? this.api.ruta(`/auditoria?${new URLSearchParams({ factura: numero, size: '50' })}`) : undefined;
  });
  private readonly series = leer<Serie[]>(() => this.api.ruta('/series'));

  protected readonly nombreEstado = NOMBRE_ESTADO;
  protected readonly nombreFactura = NOMBRE_FACTURA;
  protected readonly euros = euros;
  protected readonly momento = momento;
  protected readonly instante = instante;
  /** `F-1: 21.00 €` → `, 21,00 €`. El número de esta factura ya se sabe. */
  protected readonly detalle = (detalle: string, suyo: string | null) => {
    const resto = detalle.replace(suyo ?? '', '').replace(/^: /, '').replace(/ de $/, '').replace(/-?\d+\.\d{2}(?= €)/, numero);
    return resto ? `, ${resto}` : '';
  };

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
      this.historial.repetir();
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
      this.historial.repetir();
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
