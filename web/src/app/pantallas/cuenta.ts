import { Component, computed, inject, signal, viewChild } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Avisos } from '../comun/avisos';
import { Campo } from '../comun/campo';
import { Dialogo } from '../comun/dialogo';
import { formulario } from '../comun/formulario';
import { Sesion } from '../comun/sesion';
import { NOMBRE_ROL } from '../comun/tipos';

@Component({
  selector: 'h-cuenta',
  imports: [Campo, Dialogo, RouterLink],
  template: `
    <div class="cabecera">
      <div>
        <h1>Mi cuenta</h1>
        <p>{{ sesion.datos()?.nombre }} · {{ sesion.datos()?.correo }}</p>
      </div>
    </div>
      <section class="apartado" aria-labelledby="mis-empresas">
        <div><h2 id="mis-empresas">Mis empresas</h2></div>
        <div>
        <ul>
          @for (e of sesion.datos()?.empresas; track e.id) {
            <li>
              <div><strong>{{ e.razonSocial }}</strong><p class="suave chico">NIF {{ e.nif }} · {{ nombreRol[e.rol] }}</p></div>
              @if (e.id === sesion.empresaId()) { <span class="etiqueta">Estás aquí</span> }
              @else { <a class="boton" [routerLink]="['/e', e.id, 'inicio']">Abrir<span class="solo-lector"> {{ e.razonSocial }}</span></a> }
            </li>
          }
        </ul>
        @if (puedeCrear()) { <button type="button" class="boton" (click)="ventana.abrir()">Nueva empresa</button> }
        </div>
      </section>

      <section class="apartado" aria-labelledby="contrasena">
        <div><h2 id="contrasena">Cambiar la contraseña</h2></div>
        <form class="estrecho" novalidate (submit)="$event.preventDefault(); cambiarClave()">
          <input class="solo-lector" type="text" autocomplete="username" tabindex="-1" aria-hidden="true" readonly [value]="sesion.datos()?.correo ?? ''" />
          <h-campo etiqueta="Contraseña de ahora" tipo="password" autocompletar="current-password" [(valor)]="actual" [error]="clave.errores()['actual']" />
          <h-campo etiqueta="Contraseña nueva" tipo="password" autocompletar="new-password" ayuda="Al menos 10 caracteres. Mejor una frase que una palabra." [(valor)]="nueva" [error]="clave.errores()['nueva']" />
          <h-campo etiqueta="Repite la nueva" tipo="password" autocompletar="new-password" [(valor)]="repetida" [error]="clave.errores()['repetida']" />
          <button class="boton principal" [disabled]="clave.enviando()">Cambiar contraseña</button>
        </form>
      </section>

    <h-dialogo #ventana titulo="Nueva empresa" [fallo]="empresa.fallo()" (cerrado)="empresa.marcar({})">
      <form class="pila" novalidate (submit)="$event.preventDefault(); crearEmpresa()">
        <h-campo etiqueta="NIF" ayuda="No se puede cambiar después." [maximo]="9" [(valor)]="nif" [error]="empresa.errores()['nif']" />
        <h-campo etiqueta="Nombre o razón social" [maximo]="120" [(valor)]="razonSocial" [error]="empresa.errores()['razonSocial']" />
        <h-campo etiqueta="Domicilio" [maximo]="200" [(valor)]="domicilio" [error]="empresa.errores()['domicilio']" />
        <div class="rejilla">
          <h-campo etiqueta="Código postal" [maximo]="5" [(valor)]="codigoPostal" [error]="empresa.errores()['codigoPostal']" />
          <h-campo etiqueta="Municipio" [maximo]="80" [(valor)]="municipio" [error]="empresa.errores()['municipio']" />
        </div>
        <h-campo etiqueta="¿Vende al público?" ayuda="Comercio, hostelería, transporte… Sus facturas simplificadas pueden llegar a 3.000 €. No se puede cambiar después."
          [opciones]="siONo" [(valor)]="minorista" />
        <div class="botones">
          <button class="boton principal" [disabled]="empresa.enviando()">Crear empresa</button>
          <button type="button" class="boton" (click)="ventana.cerrar()">Volver</button>
        </div>
      </form>
    </h-dialogo>
  `,
  styles: `
    ul { margin-bottom: var(--e4); }
    strong { font-weight: 500; }
    li { display: flex; flex-wrap: wrap; justify-content: space-between; align-items: center; gap: var(--e2) var(--e4); padding: var(--e3) 0; border-bottom: 1px solid var(--linea); }
    li:first-child { padding-top: 0; }
    .estrecho { position: relative; display: grid; gap: var(--e4); max-width: 24rem; justify-items: start; }
    .estrecho h-campo { width: 100%; }
  `,
})
export class Cuenta {
  protected readonly sesion = inject(Sesion);
  private readonly avisos = inject(Avisos);
  private readonly router = inject(Router);
  private readonly ventana = viewChild.required<Dialogo>('ventana');

  protected readonly nombreRol = NOMBRE_ROL;
  protected readonly puedeCrear = computed(() => this.sesion.datos()?.empresas.some((e) => e.rol === 'ADMINISTRADOR'));

  protected readonly clave = formulario();
  protected readonly actual = signal('');
  protected readonly nueva = signal('');
  protected readonly repetida = signal('');

  protected readonly empresa = formulario();
  protected readonly nif = signal('');
  protected readonly razonSocial = signal('');
  protected readonly domicilio = signal('');
  protected readonly codigoPostal = signal('');
  protected readonly municipio = signal('');
  protected readonly minorista = signal('no');
  protected readonly siONo = [{ valor: 'no', texto: 'No' }, { valor: 'si', texto: 'Sí' }];

  protected cambiarClave(): Promise<void> | void {
    if (this.nueva() !== this.repetida()) return this.clave.marcar({ repetida: 'No coincide con la nueva' });
    return this.clave.enviar(async () => {
      await this.sesion.cambiarClave(this.actual(), this.nueva());
      [this.actual, this.nueva, this.repetida].forEach((c) => c.set(''));
      this.avisos.bien('Contraseña cambiada');
    });
  }

  protected crearEmpresa(): Promise<void> {
    return this.empresa.enviar(async () => {
      const id = await this.sesion.crearEmpresa({
        nif: this.nif(), razonSocial: this.razonSocial(), domicilio: this.domicilio(), codigoPostal: this.codigoPostal().trim(),
        municipio: this.municipio(), actividadMinorista: this.minorista() === 'si',
      });
      this.ventana().cerrar();
      this.avisos.bien(`${this.razonSocial().trim()} ya puede facturar`);
      await this.router.navigate(['/e', id, 'inicio']);
    });
  }
}
