import { Component, computed, inject, linkedSignal, signal, viewChild } from '@angular/core';
import { Api } from '../comun/api';
import { Avisos } from '../comun/avisos';
import { Campo } from '../comun/campo';
import { Dialogo } from '../comun/dialogo';
import { aDecimal, aTexto, porcentaje, precio as conDosDecimales } from '../comun/formato';
import { formulario } from '../comun/formulario';
import { Espera, leer } from '../comun/leer';
import { Paginador } from '../comun/paginador';
import { Sesion } from '../comun/sesion';
import { ClaseIva, NOMBRE_IVA, Pagina, Producto, TipoIva } from '../comun/tipos';

@Component({
  selector: 'h-productos',
  imports: [Campo, Dialogo, Espera, Paginador],
  template: `
    <div class="cabecera">
      <h1>Productos y servicios</h1>
      @if (sesion.escribe()) { <button type="button" class="boton principal al-pulgar" (click)="abrir(null)">Nuevo producto</button> }
    </div>
    <div class="filtros"><h-campo etiqueta="Buscar por nombre" tipo="search" [(valor)]="texto" /></div>
    <h-espera [de]="lista" />
    @if (lista.datos(); as p) {
      @if (p.elementos.length) {
        <div class="tabla" tabindex="0" role="region" aria-label="Lista de productos">
          <table>
            <thead><tr><th>Nombre</th><th class="importe">Precio sin IVA</th><th class="solo-ancho">IVA</th>@if (sesion.escribe()) { <th><span class="solo-lector">Acciones</span></th> }</tr></thead>
            <tbody>
              @for (p of p.elementos; track p.id) {
                <tr>
                  <td>{{ p.nombre }}<span class="solo-movil suave">{{ nombreIva(p.claseIva) }}</span></td>
                  <td class="importe">{{ conDosDecimales(p.precio) }}</td>
                  <td class="solo-ancho">{{ nombreIva(p.claseIva) }}</td>
                  @if (sesion.escribe()) {
                    <td class="importe"><button type="button" class="boton discreto" (click)="abrir(p)">Cambiar<span class="solo-lector"> {{ p.nombre }}</span></button></td>
                  }
                </tr>
              }
            </tbody>
          </table>
        </div>
        <h-paginador [(pagina)]="pagina" [paginas]="p.paginas" />
      } @else {
        <div class="vacio">
          <h2>{{ texto() ? 'Ningún producto coincide' : 'Todavía no hay productos' }}</h2>
          <p>{{ texto() ? 'Prueba con parte del nombre.' : 'Guarda lo que vendes a menudo y rellena una línea de factura con solo escribir su nombre.' }}</p>
        </div>
      }
    }
    <h-dialogo #ventana [fallo]="form.fallo()" [titulo]="elegido() ? 'Cambiar producto' : 'Nuevo producto'">
      <form class="pila" novalidate (submit)="$event.preventDefault(); guardar()">
        <h-campo etiqueta="Nombre" [obligatorio]="true" [maximo]="250" [(valor)]="nombre" [error]="form.errores()['nombre']" />
        <h-campo etiqueta="Precio sin IVA, en euros" [obligatorio]="true" [decimal]="true" [(valor)]="precio" [error]="form.errores()['precio']" />
        <h-campo etiqueta="IVA" [opciones]="clases()" [(valor)]="clase" [error]="form.errores()['claseIva']" />
        <div class="botones">
          <button class="boton principal" [disabled]="form.enviando()">Guardar producto</button>
          <button type="button" class="boton" (click)="ventana.cerrar()">Volver</button>
        </div>
      </form>
    </h-dialogo>
  `,
  styles: `
    .filtros h-campo { flex: 0 1 22rem; }
    td { vertical-align: middle; }
    td:first-child { overflow-wrap: anywhere; }
    td .boton { margin-block: calc(-1 * var(--e3)); }
    @media (max-width: 48rem) { .filtros h-campo { flex: 1 1 100%; } }
  `,
})
export class Productos {
  protected readonly sesion = inject(Sesion);
  private readonly api = inject(Api);
  private readonly avisos = inject(Avisos);
  protected readonly form = formulario();
  private readonly ventana = viewChild.required<Dialogo>('ventana');

  protected readonly texto = signal('');
  protected readonly pagina = linkedSignal({ source: () => this.texto(), computation: () => 0 });
  protected readonly lista = leer<Pagina<Producto>>(() =>
    this.api.ruta(`/productos?${new URLSearchParams({ texto: this.texto().trim(), page: String(this.pagina()), size: '20' })}`),
  );
  private readonly tipos = leer<TipoIva[]>(() => this.api.ruta('/tipos-iva'));
  protected readonly clases = computed(() =>
    (['GENERAL', 'REDUCIDO', 'SUPERREDUCIDO'] as const).map((valor) => ({ valor, texto: this.nombreIva(valor) })),
  );
  protected readonly conDosDecimales = conDosDecimales;

  protected readonly elegido = signal<Producto | null>(null);
  protected readonly nombre = signal('');
  protected readonly precio = signal('');
  protected readonly clase = signal<string>('GENERAL');

  protected nombreIva(clase: ClaseIva): string {
    const tipo = this.tipos.datos()?.find((t) => t.clase === clase);
    return NOMBRE_IVA[clase] + (tipo ? `, ${porcentaje(tipo.porcentaje)}` : '');
  }

  protected abrir(producto: Producto | null): void {
    this.elegido.set(producto);
    this.nombre.set(producto?.nombre ?? '');
    this.precio.set(producto ? aTexto(producto.precio) : '');
    this.clase.set(producto?.claseIva ?? 'GENERAL');
    this.form.marcar({});
    this.ventana().abrir();
  }

  protected guardar(): Promise<void> | void {
    const precio = aDecimal(this.precio());
    if (this.precio().trim() && precio === null) return this.form.marcar({ precio: 'Escribe un número, como 12,50' });
    return this.form.enviar(async () => {
      const datos = { nombre: this.nombre(), precio, claseIva: this.clase() };
      const anterior = this.elegido();
      const guardado = anterior ? await this.api.cambiar<Producto>(`/productos/${anterior.id}`, datos) : await this.api.crear<Producto>('/productos', datos);
      this.ventana().cerrar();
      this.avisos.bien(`Guardado: ${guardado.nombre}`);
      this.lista.repetir();
    });
  }
}
