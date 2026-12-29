import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Espera, leer } from '../comun/leer';
import { Acerca } from '../comun/tipos';

@Component({
  selector: 'h-acerca',
  imports: [Espera, RouterLink],
  template: `
    <header><a class="ancha" routerLink="/">huella</a></header>
    <main class="pila">
      <a routerLink="/">Volver a la aplicación</a>
      <h1>Acerca de huella</h1>
      <div class="nota">
        <p><strong>Este sistema no tiene declaración responsable (RD 1007/2023, art. 13). No envía nada a la AEAT y no sirve para facturar.</strong></p>
      </div>
      <p>
        huella es un proyecto de demostración. Genera los registros de facturación encadenados que describe el reglamento, pero esta
        versión no los envía, así que no cumple el reglamento en ninguna de sus dos modalidades. Quien la adapte para facturar de verdad pasa a
        ser su productor y tiene que hacer su propia declaración.
      </p>
      <h-espera [de]="acerca" />
      @if (acerca.datos(); as a) {
        <section class="sistema" aria-labelledby="sistema">
          <h2 id="sistema">Lo que huella dice de sí misma en cada registro</h2>
          <dl class="datos">
            <dt>Sistema</dt><dd>{{ a.sistema }} ({{ a.idSistema }})</dd>
            <dt>Versión</dt><dd>{{ a.version }}</dd>
            @if (a.productor; as p) { <dt>Productor</dt><dd>{{ p.nombre }}, {{ p.identificador }}</dd> }
            <dt>Solo funciona como VERI*FACTU</dt><dd>{{ a.soloVerifactu === 'S' ? 'Sí' : 'No' }}</dd>
            <dt>Puede llevar varias empresas</dt><dd>{{ a.multiOt === 'S' ? 'Sí' : 'No' }}</dd>
          </dl>
          @if (!a.productor) { <p class="suave chico">El productor se ve al entrar.</p> }
        </section>
        @if (a.demo) {
          <p>En la demo, las empresas, los nombres y los NIF son los de los ejemplos de la AEAT. No escribas datos reales de nadie.</p>
        }
      }
      <p><a href="https://github.com/LucasPrezFdez/huella">Código en GitHub</a> · <a href="/api-docs">Documentación de la API</a> · <a href="/archivo-OFL.txt">Licencia de la tipografía Archivo</a></p>
    </main>
  `,
  styles: `
    header { padding: 1rem max(1rem, (100% - 46rem) / 2); background: var(--banda); }
    header a { color: #fff; font-size: 1.5rem; line-height: 1.5; letter-spacing: -0.035em; text-decoration: none; }
    header a:hover { color: #fff; }
    header :focus-visible { outline-color: #fff; }
    main { width: min(100% - 2rem, 46rem); margin: 2.5rem auto; }
    .sistema { padding-top: 1rem; border-top: 2px solid var(--tinta); }
    .sistema h2 { margin-bottom: 1rem; }
    dl + p { margin-top: 1rem; }
  `,
})
export class PantallaAcerca {
  protected readonly acerca = leer<Acerca>(() => '/api/acerca');
}
