# Huella

*Nombre provisional.*

Programa de facturación para pymes y autónomos, con varias empresas en la misma instalación. Genera los registros de facturación encadenados que exige el reglamento antifraude (Real Decreto 1007/2023) y los envía a un simulador del servicio VERI\*FACTU de la Agencia Tributaria, construido a partir de su documentación oficial.

Es un proyecto de portfolio. Lo que quiero demostrar es cómo se construye software de gestión de empresa: un dominio regulado, concurrencia, integración con un servicio externo poco tolerante, roles, aislamiento entre empresas y auditoría.

**Estado:** M0, la validación, cerrado el 14-12-2026: los siete puntos están hechos, con las huellas oficiales reproducidas, y aceptados los ADR-001 y 002. Siguiente: M1, el núcleo de facturación. Sus ADR (003 a 006 y 012) están propuestos; el código empieza con el prototipo de la numeración. Ver [`docs/m0-validacion.md`](docs/m0-validacion.md).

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

No es un sistema de facturación certificado y no sirve para facturar. No se conecta a la AEAT: los registros van a un simulador. Quien fabrica o comercializa un sistema de facturación tiene que firmar una declaración responsable, y este proyecto no la tiene.

Todos los datos de la demo son inventados.
