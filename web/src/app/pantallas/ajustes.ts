import { Component, inject, linkedSignal, signal, viewChild } from '@angular/core';
import { Api } from '../comun/api';
import { Avisos } from '../comun/avisos';
import { Campo } from '../comun/campo';
import { Dialogo } from '../comun/dialogo';
import { formulario } from '../comun/formulario';
import { Espera, leer } from '../comun/leer';
import { Sesion } from '../comun/sesion';
import { Empresa, NOMBRE_ROL, NOMBRE_SERIE, Serie, UsuarioDeEmpresa } from '../comun/tipos';

const opciones = (nombres: Record<string, string>) => Object.entries(nombres).map(([valor, texto]) => ({ valor, texto }));

@Component({
  selector: 'h-ajustes',
  imports: [Campo, Dialogo, Espera],
  template: `
    <div class="cabecera">
      <div>
        <h1>Ajustes</h1>
        @if (!sesion.administra()) { <p>Solo un administrador de la empresa puede cambiarlos.</p> }
      </div>
    </div>
      <section class="apartado" aria-labelledby="datos-fiscales">
        <div><h2 id="datos-fiscales">Datos fiscales</h2>@if (sesion.administra()) { <p>Un cambio solo afecta a las facturas que emitas a partir de ahora.</p> }</div>
        <div>
        <h-espera [de]="empresa" />
        @if (empresa.datos(); as e) {
          <form class="pila" novalidate (submit)="$event.preventDefault(); guardarEmpresa()">
            <dl class="datos">
              <dt>NIF</dt><dd class="num">{{ e.nif }}</dd>
              <dt>Número de instalación</dt><dd class="codigo">{{ e.numeroInstalacion }}</dd>
            </dl>
            <p class="suave chico">Estos dos no se pueden cambiar. Van en cada registro de esta empresa.</p>
            <div class="campos">
              <h-campo etiqueta="Razón social" [bloqueado]="!sesion.administra()" [maximo]="120" [(valor)]="razonSocial" [error]="datos.errores()['razonSocial']" />
              <h-campo etiqueta="Domicilio" [bloqueado]="!sesion.administra()" [maximo]="200" [(valor)]="domicilio" [error]="datos.errores()['domicilio']" />
              <h-campo etiqueta="Código postal" [bloqueado]="!sesion.administra()" [maximo]="5" [(valor)]="codigoPostal" [error]="datos.errores()['codigoPostal']" />
              <h-campo etiqueta="Municipio" [bloqueado]="!sesion.administra()" [maximo]="80" [(valor)]="municipio" [error]="datos.errores()['municipio']" />
            </div>
            @if (sesion.administra()) {
              <div class="botones"><button class="boton principal" [disabled]="datos.enviando()">Guardar datos</button></div>
            }
          </form>
        }
        </div>
      </section>

      <section class="apartado" aria-labelledby="series">
        <div><h2 id="series">Series</h2><p>Cada una lleva su propia numeración, sin huecos.</p></div>
        <div>
        <h-espera [de]="series" />
        @if (series.datos(); as lista) {
          <div class="tabla" tabindex="0" role="region" aria-label="Lista de series">
            <table>
              <thead><tr><th>Código</th><th>Para</th></tr></thead>
              <tbody>@for (s of lista; track s.id) { <tr><td class="num">{{ s.codigo }}</td><td>{{ nombreSerie[s.tipo] }}</td></tr> }</tbody>
            </table>
          </div>
        }
        @if (sesion.administra()) {
          <form class="filtros" novalidate (submit)="$event.preventDefault(); crearSerie()">
            <h-campo etiqueta="Código nuevo" ayuda="Hasta 10 letras o cifras." [maximo]="10" [(valor)]="codigo" [error]="serie.errores()['codigo']" />
            <h-campo etiqueta="Para" ayuda="No se puede cambiar después." [opciones]="tiposDeSerie" [(valor)]="tipoSerie" [error]="serie.errores()['tipo']" />
            <button class="boton" [disabled]="serie.enviando()">Crear serie</button>
          </form>
        }
        </div>
      </section>

      @if (sesion.administra()) {
        <section class="apartado" aria-labelledby="accesos">
          <div><h2 id="accesos">Quién tiene acceso</h2><p>El rol decide qué puede hacer cada persona en esta empresa.</p></div>
          <div>
          <h-espera [de]="usuarios" />
          @if (usuarios.datos(); as lista) {
            <div class="tabla" tabindex="0" role="region" aria-label="Lista de accesos">
              <table>
                <thead><tr><th class="solo-ancho">Nombre</th><th class="solo-ancho">Correo</th><th>Rol</th><th><span class="solo-lector">Acciones</span></th></tr></thead>
                <tbody>
                  @for (u of lista; track u) {
                    <tr>
                      <td class="solo-ancho">{{ u.nombre }}</td>
                      <td class="solo-ancho">{{ u.correo }}</td>
                      <td><span class="solo-movil">{{ u.nombre }}</span><h-campo [compacto]="true" etiqueta="Rol de {{ u.nombre }}" [opciones]="roles" [valor]="u.rol" (valorChange)="cambiarRol(u, $event)" /></td>
                      <td class="derecha"><button type="button" class="boton discreto" (click)="elegido.set(u); retirada.abrir()">Quitar<span class="solo-lector"> a {{ u.nombre }}</span></button></td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          }
          <form class="filtros" novalidate (submit)="$event.preventDefault(); darAcceso()">
            <h-campo etiqueta="Correo" tipo="email" ayuda="De alguien que ya tenga usuario." [(valor)]="correo" [error]="acceso.errores()['correo']" />
            <h-campo etiqueta="Rol" ayuda="Se puede cambiar después." [opciones]="roles" [(valor)]="rol" [error]="acceso.errores()['rol']" />
            <button class="boton" [disabled]="acceso.enviando()">Dar acceso</button>
          </form>
          <p class="nuevo">¿Aún no tiene usuario? <button type="button" class="boton" (click)="alta.abrir()">Crear usuario</button></p>
          </div>
        </section>
      }
    <h-dialogo #alta [fallo]="nuevo.fallo()" (cerrado)="nuevo.marcar({})" titulo="Crear usuario">
      <form class="pila" novalidate (submit)="$event.preventDefault(); crearUsuario()">
        <h-campo etiqueta="Nombre" [maximo]="120" [(valor)]="nombreNuevo" [error]="nuevo.errores()['nombre']" />
        <h-campo etiqueta="Su correo" tipo="email" ayuda="Entrará con él." [(valor)]="correoNuevo" [error]="nuevo.errores()['correo']" />
        <h-campo etiqueta="Contraseña para empezar" ayuda="Al menos 10 caracteres. Dásela tú y dile que la cambie en «Mi cuenta»." [(valor)]="claveNueva" [error]="nuevo.errores()['clave']" />
        <h-campo etiqueta="Qué podrá hacer" [opciones]="roles" [(valor)]="rolNuevo" [error]="nuevo.errores()['rol']" />
        <div class="botones">
          <button class="boton principal" [disabled]="nuevo.enviando()">Crear usuario</button>
          <button type="button" class="boton" (click)="alta.cerrar()">Volver</button>
        </div>
      </form>
    </h-dialogo>
    <h-dialogo #retirada [fallo]="acceso.fallo()" (cerrado)="acceso.marcar({})" titulo="¿Quitar el acceso a {{ elegido()?.nombre }}?">
      <p>Dejará de ver esta empresa. Lo que ha hecho sigue en la auditoría.</p>
      <div class="botones">
        <button type="button" class="boton peligro" [disabled]="acceso.enviando()" (click)="quitarAcceso()">Quitar acceso</button>
        <button type="button" class="boton" (click)="retirada.cerrar()">Volver</button>
      </div>
    </h-dialogo>
  `,
  styles: `
    .campos { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 22rem), 1fr)); gap: 1rem; }
    form.filtros { margin: 1.5rem 0 0; align-items: start; }
    form.filtros h-campo { flex: 0 1 17rem; }
    form.filtros .boton { margin-top: 1.6rem; }
    .nuevo { display: flex; flex-wrap: wrap; align-items: center; gap: 0.75rem; margin-top: 1.5rem; }
    td { vertical-align: middle; }
    td h-campo { min-width: 10.5rem; }
    h-dialogo .botones { margin-top: 1.25rem; }
    @media (max-width: 40rem) { form.filtros .boton { margin-top: 0; } form.filtros h-campo { flex: 1 1 100%; } }
  `,
})
export class Ajustes {
  protected readonly sesion = inject(Sesion);
  private readonly api = inject(Api);
  private readonly avisos = inject(Avisos);
  private readonly alta = viewChild.required<Dialogo>('alta');
  private readonly retirada = viewChild.required<Dialogo>('retirada');

  protected readonly empresa = leer<Empresa>(() => this.api.ruta());
  protected readonly series = leer<Serie[]>(() => this.api.ruta('/series'));
  protected readonly usuarios = leer<UsuarioDeEmpresa[]>(() => (this.sesion.administra() ? this.api.ruta('/usuarios') : undefined));

  protected readonly datos = formulario();
  protected readonly razonSocial = linkedSignal(() => this.empresa.datos()?.razonSocial ?? '');
  protected readonly domicilio = linkedSignal(() => this.empresa.datos()?.domicilio ?? '');
  protected readonly codigoPostal = linkedSignal(() => this.empresa.datos()?.codigoPostal ?? '');
  protected readonly municipio = linkedSignal(() => this.empresa.datos()?.municipio ?? '');

  protected readonly serie = formulario();
  protected readonly codigo = signal('');
  protected readonly tipoSerie = signal('ORDINARIA');
  protected readonly tiposDeSerie = opciones(NOMBRE_SERIE);
  protected readonly nombreSerie = NOMBRE_SERIE;

  protected readonly acceso = formulario();
  protected readonly correo = signal('');
  protected readonly rol = signal('CONSULTA');
  protected readonly roles = opciones(NOMBRE_ROL);
  protected readonly nuevo = formulario();
  protected readonly nombreNuevo = signal('');
  protected readonly correoNuevo = signal('');
  protected readonly claveNueva = signal('');
  protected readonly rolNuevo = signal('FACTURACION');
  protected readonly elegido = signal<UsuarioDeEmpresa | null>(null);

  protected guardarEmpresa(): Promise<void> {
    return this.datos.enviar(async () => {
      await this.api.cambiar('', {
        razonSocial: this.razonSocial(), domicilio: this.domicilio(), codigoPostal: this.codigoPostal().trim(), municipio: this.municipio(),
      });
      await this.sesion.cargar();
      this.empresa.repetir();
      this.avisos.bien('Datos fiscales guardados');
    });
  }

  protected crearSerie(): Promise<void> {
    return this.serie.enviar(async () => {
      const nueva = await this.api.crear<Serie>('/series', { codigo: this.codigo().trim().toUpperCase(), tipo: this.tipoSerie() });
      this.codigo.set('');
      this.series.repetir();
      this.avisos.bien(`Serie ${nueva.codigo} creada`);
    });
  }

  protected darAcceso(): Promise<void> {
    return this.acceso.enviar(async () => {
      const nuevo = await this.api.crear<UsuarioDeEmpresa>('/usuarios', { correo: this.correo(), rol: this.rol() });
      this.correo.set('');
      this.usuarios.repetir();
      this.avisos.bien(`${nuevo.nombre} ya tiene acceso`);
    });
  }

  protected crearUsuario(): Promise<void> {
    return this.nuevo.enviar(async () => {
      const usuario = await this.api.crear<UsuarioDeEmpresa>('/usuarios/nuevos', {
        nombre: this.nombreNuevo(), correo: this.correoNuevo().trim(), clave: this.claveNueva(), rol: this.rolNuevo(),
      });
      [this.nombreNuevo, this.correoNuevo, this.claveNueva].forEach((c) => c.set(''));
      this.alta().cerrar();
      this.usuarios.repetir();
      this.avisos.bien(`${usuario.nombre} ya puede entrar`);
    });
  }

  protected async cambiarRol(usuario: UsuarioDeEmpresa, rol: string): Promise<void> {
    await this.acceso.enviar(async () => {
      await this.api.cambiar(`/usuarios/${usuario.id}`, { rol });
      this.avisos.bien(`Rol de ${usuario.nombre} cambiado`);
    });
    await this.alDia();
  }

  protected async quitarAcceso(): Promise<void> {
    const usuario = this.elegido();
    if (!usuario) return;
    await this.acceso.enviar(async () => {
      await this.api.quitar(`/usuarios/${usuario.id}`);
      this.retirada().cerrar();
      this.avisos.bien(`${usuario.nombre} ya no tiene acceso`);
      await this.alDia();
    });
  }

  /** Quien administra puede haberse cambiado o quitado su propio acceso. */
  private async alDia(): Promise<void> {
    await this.sesion.cargar().catch(() => null);
    if (this.sesion.empresa()) this.usuarios.repetir();
    else location.assign('/');
  }
}
