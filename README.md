# Huella

*Nombre provisional.*

Programa de facturación para pymes y autónomos, con varias empresas en la misma instalación. Genera los registros de facturación encadenados que exige el reglamento antifraude (Real Decreto 1007/2023), los guarda de forma inalterable y comprueba que nadie los ha tocado.

Es un proyecto de portfolio. Lo que quiero demostrar es cómo se construye software de gestión de empresa: un dominio regulado, concurrencia, roles, aislamiento entre empresas y auditoría.

**Estado:** en desarrollo, en el M1, el núcleo de facturación. Ver el [plan](docs/plan.md).

## Pruébalo

Solo hace falta Docker:

```sh
git clone https://github.com/LucasPrezFdez/huella.git
cd huella
docker compose up --build
```

Cuando arranque, entra en <http://localhost:8080>. La API está documentada en <http://localhost:8080/api-docs>. Hay dos empresas de ejemplo y un usuario por rol, todos con la contraseña `prueba-huella`:

| Usuario | Rol |
|---|---|
| `admin@ejemplo.test` | Administrador en las dos empresas |
| `facturacion@ejemplo.test` | Facturación en una y consulta en la otra |
| `consulta@ejemplo.test` | Consulta en las dos |

La demo solo admite los NIF de ejemplo de la AEAT: no escribas uno real. `docker compose down -v` borra los datos.

## Documentación

| Documento | Qué contiene |
|---|---|
| [`docs/propuesta.md`](docs/propuesta.md) | Problema, usuarios, funciones, retos técnicos, stack propuesto y riesgos |
| [`docs/plan.md`](docs/plan.md) | Forma de trabajar e hitos M0–M4 con entregables, criterios de cierre medibles y decisiones pendientes |
| [`docs/m0-validacion.md`](docs/m0-validacion.md) | Lo que hay que comprobar antes de escribir código, con sus resultados |
| [`docs/m0/`](docs/m0/) | Anexos del M0, uno por punto, con las fuentes y lo que no se pudo comprobar |
| [`docs/m1/`](docs/m1/) | Fuentes y dudas abiertas de los ADR del M1 |
| [`docs/adr/`](docs/adr/) | Registro de decisiones de arquitectura (MADR 4.0) |
| [`docs/fuentes.md`](docs/fuentes.md) | Normativa y documentación técnica de la AEAT, con lo que está verificado y lo que no |
| [`m0/`](m0/) | Scripts del M0 (las huellas oficiales en Node y en Java) y copias del WSDL, los XSD y el catálogo de errores de la AEAT |

## Aviso

No es un sistema de facturación certificado y no sirve para facturar. **La versión 1.0.0 no envía los registros a la AEAT ni a ningún simulador, y tampoco los firma, así que no cumple el reglamento en ninguna modalidad.** El envío a un simulador propio llegará en la 1.1.0. Quien fabrica o comercializa un sistema de facturación tiene que firmar una declaración responsable, y este proyecto no la tiene.

Todos los datos de la demo son inventados.
