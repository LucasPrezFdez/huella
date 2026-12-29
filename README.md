# huella

[Read it in English](README.en.md)

Facturación para pymes y autónomos, con varias empresas en la misma instalación. Cada factura emitida deja un registro encadenado con el anterior, como describe el reglamento antifraude (Real Decreto 1007/2023), y la aplicación comprueba que nadie ha tocado ninguno.

> **Es una demostración y no sirve para facturar.** Esta versión no envía los registros a la AEAT ni los firma, así que no cumple el reglamento en ninguna de sus modalidades, y no tiene declaración responsable.

![Una factura emitida, con la huella de su registro](docs/capturas/factura.png)

## Pruébalo

Solo hace falta Docker:

```sh
git clone https://github.com/LucasPrezFdez/huella.git
cd huella
docker compose up --build
```

La primera vez tarda unos minutos en compilar. Después abre <http://localhost:8080> y elige uno de los tres usuarios de ejemplo:

| Usuario | Qué puede hacer |
|---|---|
| `admin@ejemplo.test` | Todo, en las dos empresas |
| `facturacion@ejemplo.test` | Emitir en una empresa y consultar la otra |
| `consulta@ejemplo.test` | Ver las dos sin cambiar nada |

La contraseña es `prueba-huella`. Solo se admiten los NIF de ejemplo de la AEAT: no escribas uno real. `docker compose down -v` borra los datos.

**Qué mirar en cinco minutos:** emite el borrador que ya está preparado, descarga su PDF, busca su registro en «Registros» y pulsa «Comprobar la cadena». Después entra como consulta y verás qué desaparece.

## Lo que hace

- Facturas completas, simplificadas y rectificativas por diferencias, con IVA del 21, 10 y 4 % y retención de IRPF.
- PDF con el código QR tributario.
- Un registro de alta o de anulación por cada operación, con su huella y su XML.
- Libro de facturas emitidas, con descarga en CSV.
- Un inicio con lo cobrado, lo pendiente y lo vencido, y cobros anotados por factura, también por partes.
- Clientes, productos, series, tres roles por empresa y una auditoría de quién hizo qué.

## Lo que garantiza, y cómo se comprueba

Cada afirmación tiene un test que se ejecuta en cada cambio contra un PostgreSQL real.

| Garantía | Cómo se comprueba |
|---|---|
| La numeración no tiene huecos ni repetidos | 50 hilos emiten 1.000 facturas a la vez, y otra vez haciendo fallar una de cada diez ([`EmisionTest`](src/test/java/io/github/lucasprezfdez/huella/facturacion/EmisionTest.java)) |
| Una empresa nunca ve los datos de otra | Se prueba cada endpoint con identificadores ajenos. Si se añade uno sin su prueba, el test falla ([`AislamientoTest`](src/test/java/io/github/lucasprezfdez/huella/AislamientoTest.java)) |
| Nadie cambia un registro sin que se note | La base de datos rechaza el cambio. Si un superusuario se la salta, el verificador encuentra cualquier campo alterado ([`RegistrosTest`](src/test/java/io/github/lucasprezfdez/huella/registro/RegistrosTest.java)) |
| La huella es la que define la AEAT | Coincide con los ejemplos oficiales, y el XML valida contra los esquemas de la AEAT ([`HuellaTest`](src/test/java/io/github/lucasprezfdez/huella/registro/HuellaTest.java)) |
| Los totales cuadran al céntimo | Tests de propiedades con importes generados ([`TotalesTest`](src/test/java/io/github/lucasprezfdez/huella/facturacion/calculo/TotalesTest.java)) |
| La interfaz es accesible | Playwright recorre todas las pantallas en escritorio, en oscuro y en móvil, y axe no encuentra ningún fallo ([`web/e2e`](web/e2e)) |

Nada de esto demuestra que la AEAT aceptaría los registros: sin certificado no se puede probar ([ADR-002](docs/adr/002-entorno-de-pruebas-y-simulador.md)).

![La cadena de registros](docs/capturas/registros.png)

## Cómo está hecho

Java 25, Spring Boot 4, PostgreSQL 19 y Angular 22. Una sola aplicación, separada en módulos que Spring Modulith vigila.

```mermaid
flowchart TB
    persona(["<b>Persona</b><br/>administra, factura o consulta"])
    subgraph instalacion ["huella"]
        web["<b>Interfaz</b><br/>[Angular]<br/>No hace cuentas: se las pide a la API"]
        subgraph app ["Aplicación [Java, Spring Boot]"]
            facturacion["<b>facturacion</b><br/>borradores, numeración, PDF y libro"]
            registro["<b>registro</b><br/>huella, cadena, XML y verificador"]
            catalogo["<b>catalogo</b><br/>clientes, productos e IVA"]
            empresas["<b>empresas</b><br/>sesión, roles y empresa activa"]
            auditoria["<b>auditoria</b><br/>quién hizo qué"]
        end
        bd[("<b>PostgreSQL</b><br/>aislamiento por filas y registros<br/>que no se pueden cambiar")]
    end
    persona -->|HTTPS| web
    web -->|JSON| app
    facturacion --> registro
    facturacion --> catalogo
    app -->|SQL| bd
```

Las decisiones difíciles, con las opciones que se descartaron:

- [Cómo numerar sin huecos cuando dos personas emiten a la vez](docs/adr/005-numeracion-sin-huecos.md)
- [Cómo aislar las empresas aunque a alguien se le olvide un filtro](docs/adr/004-aislamiento-entre-empresas.md)
- [Cómo hacer que un registro no se pueda cambiar](docs/adr/007-inmutabilidad-de-los-registros.md)
- [Dónde se redondea](docs/adr/006-redondeo-de-importes.md)

El resto está en [`docs/adr`](docs/adr/). Con la aplicación en marcha, entra con un usuario y prueba la API en `/api-docs`; su contrato está en [`docs/openapi.json`](docs/openapi.json).

## Desarrollo

```sh
./mvnw verify                        # hacen falta el JDK 25 y Docker
cd web && npm ci && npm test         # hace falta Node 24
npm start                            # la interfaz en :4200, contra la API en :8080
```

## Qué falta

- Enviar los registros a un simulador propio de la AEAT, en la versión 1.1.0.
- Recuperar una contraseña olvidada: los usuarios los crea un administrador y cada uno cambia la suya, pero huella no envía correos.
- Todo lo que la [propuesta](docs/propuesta.md#fuera-de-alcance) deja fuera a propósito.

Ya existe [lacre](https://github.com/manuel-umu/lacre), un componente en Java para los registros de VERI\*FACTU. huella es una aplicación completa, con sus usuarios y sus facturas.

## Más documentación

La [propuesta](docs/propuesta.md), el [plan](docs/plan.md), las [fuentes normativas](docs/fuentes.md) con lo que está verificado y lo que no, y las [comprobaciones previas](docs/m0-validacion.md).

## Uso de IA

Este proyecto se ha hecho con ayuda de Claude Code. Cada PR dice qué hizo la IA y cómo se ha revisado.
