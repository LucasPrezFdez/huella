import { Component, inject, linkedSignal, signal, viewChild } from '@angular/core';
import { Api } from '../comun/api';
import { Avisos } from '../comun/avisos';
import { Campo } from '../comun/campo';
import { Dialogo } from '../comun/dialogo';
import { Espera, leer } from '../comun/leer';
import { Paginador } from '../comun/paginador';
import { Sesion } from '../comun/sesion';
import { Cliente, Pagina } from '../comun/tipos';
import { FormularioCliente } from './formulario-cliente';

@Component({
  selector: 'h-clientes',
  imports: [Campo, Dialogo, Espera, FormularioCliente, Paginador],
  template: `
    <div class="cabecera">
      <h1>Clientes</h1>
      @if (sesion.escribe()) { <button type="button" class="boton principal" (click)="abrir(null)">Nuevo cliente</button> }
    </div>
    <div class="filtros"><h-campo etiqueta="Buscar por nombre o NIF" tipo="search" [(valor)]="texto" /></div>
    <h-espera [de]="lista" />
    @if (lista.datos(); as p) {
      @if (p.elementos.length) {
        <div class="tabla" tabindex="0" role="region" aria-label="Lista de clientes">
          <table>
            <thead><tr><th>Nombre</th><th>NIF</th><th class="solo-ancho">Domicilio</th>@if (sesion.escribe()) { <th><span class="solo-lector">Acciones</span></th> }</tr></thead>
            <tbody>
              @for (c of p.elementos; track c.id) {
                <tr>
                  <td class="nombre">{{ c.nombre }}</td>
                  <td class="num">{{ c.nif }}</td>
                  <td class="solo-ancho">{{ c.domicilio }}, {{ c.codigoPostal }} {{ c.municipio }}</td>
                  @if (sesion.escribe()) {
                    <td class="derecha"><button type="button" class="boton discreto" (click)="abrir(c)">Cambiar<span class="solo-lector"> {{ c.nombre }}</span></button></td>
                  }
                </tr>
              }
            </tbody>
          </table>
        </div>
        <h-paginador [(pagina)]="pagina" [paginas]="p.paginas" />
      } @else {
        <div class="vacio">
          <h2>{{ texto() ? 'Ningún cliente coincide' : 'Todavía no hay clientes' }}</h2>
          <p>{{ texto() ? 'Prueba con parte del nombre o del NIF.' : 'Los necesitas para hacer facturas completas.' }}</p>
        </div>
      }
    }
    <h-dialogo #ventana [titulo]="elegido() ? 'Cambiar cliente' : 'Nuevo cliente'" (cerrado)="abierto.set(false)">
      @if (abierto()) {
        @if (elegido()) { <p class="explica suave">Las facturas ya emitidas conservan los datos que tenían.</p> }
        <h-formulario-cliente [cliente]="elegido()" [alGuardar]="guardado" (cancelado)="ventana.cerrar()" />
      }
    </h-dialogo>
  `,
  styles: `.explica { margin-bottom: 1rem; } .filtros h-campo { flex: 0 1 22rem; } .nombre { font-weight: 600; }`,
})
export class Clientes {
  protected readonly sesion = inject(Sesion);
  private readonly api = inject(Api);
  private readonly avisos = inject(Avisos);
  private readonly ventana = viewChild.required<Dialogo>('ventana');

  protected readonly texto = signal('');
  protected readonly pagina = linkedSignal({ source: () => this.texto(), computation: () => 0 });
  protected readonly elegido = signal<Cliente | null>(null);
  protected readonly abierto = signal(false);
  protected readonly lista = leer<Pagina<Cliente>>(() =>
    this.api.ruta(`/clientes?${new URLSearchParams({ texto: this.texto().trim(), page: String(this.pagina()), size: '20' })}`),
  );

  protected abrir(cliente: Cliente | null): void {
    this.elegido.set(cliente);
    this.abierto.set(true);
    this.ventana().abrir();
  }

  protected readonly guardado = (cliente: Cliente): void => {
    this.ventana().cerrar();
    this.avisos.bien(`Guardado: ${cliente.nombre}`);
    this.lista.repetir();
  };
}
