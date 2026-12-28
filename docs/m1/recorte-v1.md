# Recorte para llegar antes a la versión 1

Fecha: 28-12-2026. **Aceptadas las dos decisiones ese mismo día.** La segunda está en el [ADR-014](../adr/014-inicio-de-sesion-con-spring-security.md). Este documento queda como la propuesta original.

## Qué se propone

Hoy la demo llega al final del M4, detrás de todo el envío a la AEAT. La propuesta es publicar la 1.0.0 sin el envío y añadirlo después.

| | Con el plan actual | Con el recorte |
|---|---|---|
| **1.0.0** | M1, M2, M3 y M4 | M1, M2 y el M4 sin el estado de los envíos |
| **1.1.0** | — | M3: *outbox*, cliente SOAP, simulador y prueba de caos |
| **Inicio de sesión** | Keycloak | Spring Security, con los usuarios en la base de datos |

**Entra en la 1.0.0:**

- facturas del subconjunto fiscal ya decidido, con numeración sin huecos;
- registros de alta y de anulación encadenados, inalterables en la base de datos y con su verificador;
- XML de cada registro validado contra los XSD;
- PDF con QR;
- interfaz Angular fina y demo desplegada, con un usuario por rol;
- los tests de concurrencia, de propiedades, de aislamiento y de extremo a extremo.

**Queda para después:** todo el M3 y la subsanación, que solo tiene sentido cuando hay respuestas de la AEAT.

Son dos decisiones independientes. Se puede aceptar una y rechazar la otra.

## Decisión 1: dejar el envío para la 1.1.0

- **A favor:** el M3 es el hito con más piezas y no hace falta para enseñar la numeración, la cadena ni el PDF.
- **A favor:** se añade sin rehacer nada. El registro ya existe y el envío lo lee. La forma del *outbox* se decide en el ADR-009, como estaba previsto.
- **En contra:** la 1.0.0 no enseña la integración con un servicio externo que falla, que es uno de los cinco retos de la [propuesta](../propuesta.md). [lacre](https://github.com/manuel-umu/lacre) sí la tiene.

**Lo que obliga a cambiar:**

- **La leyenda del PDF.** «Factura verificable en la sede electrónica de la AEAT» solo se puede poner si se remiten todos los registros ([anexo 04-05](../m0/04-05-multiempresa-y-fiscal.md), RD 1619/2012, art. 6.5). La 1.0.0 no la llevaría. En su lugar, una marca visible: «Demostración. Sin validez fiscal».
- **El QR.** Se genera según la especificación, pero el cotejo no encontraría las facturas de la demo, porque nadie las ha enviado. La aplicación tiene que decirlo junto al QR. Con el simulador pasaría lo mismo.
- **El README.** Hoy dice que los registros se envían a un simulador. Tendría que decir que eso llega en la 1.1.0.
- **El modo VERI\*FACTU.** La orden exime de firmar los registros solo mientras se actúa como VERI\*FACTU, es decir, enviándolos. La 1.0.0 no envía ni firma, así que no cumple el reglamento en ninguna modalidad. huella tampoco cumplía con el simulador (ADR-012), pero hay que decirlo claro.

## Decisión 2: Spring Security en lugar de Keycloak

- **A favor:** la demo y el Compose tienen un contenedor menos que configurar, desplegar y mantener.
- **A favor:** Keycloak no sale en ninguna de las 20 ofertas del M0. Spring Security tampoco, pero viene con Spring Boot, que sale en 4.
- **A favor:** los roles por empresa ya iban en la base de datos de huella. Volver a un proveedor OIDC solo cambiaría el inicio de sesión.
- **En contra:** el ADR-001 ya descartó esta opción: en una aplicación de empresa se espera un proveedor de identidad. El argumento sigue siendo válido. La diferencia es que aquí la sesión, el cifrado de las contraseñas y la protección CSRF los pone Spring Security, no código propio.
- **En contra:** huella pasa a guardar contraseñas, aunque solo sean las de los usuarios de la demo.

### Si se cambia Keycloak

Un ADR nuevo, el 014, sustituye solo la parte de autenticación del ADR-001. El issue M1-09 pasaría a tener estos criterios:

- [ ] Inicio y cierre de sesión con Spring Security y una cookie `HttpOnly`, `Secure` y `SameSite`.
- [ ] Las contraseñas se guardan con el `DelegatingPasswordEncoder`, y ninguna aparece en el log.
- [ ] Un usuario que no existe y una contraseña mala dan la misma respuesta.
- [ ] Una petición de escritura sin el token CSRF se rechaza.
- [ ] La sesión cambia de identificador al entrar y deja de valer al salir.
- [ ] Varios intentos fallidos seguidos frenan los siguientes.

Quedan fuera el registro de usuarios, la recuperación de la contraseña y el segundo factor.

## Qué issues del M1 cambian

| Issue | Cambio |
|---|---|
| M1-09 | Los criterios de arriba, si se acepta la decisión 2 |
| M1-25 | El Compose pasa de tres contenedores a dos, si se acepta la decisión 2 |
| Los demás | Ninguno |

El recorte ahorra poco en el M1. Lo que adelanta la demo es quitar el M3 de en medio.

## Si aun así es largo

No lo propongo ahora, pero es lo siguiente que miraría:

- **Rectificativas R4 y R5** (M1-23). Sin R5 no se podría corregir una simplificada, así que habría que dejar fuera también las F2.
- **Gestión de usuarios** (M1-13). La demo puede funcionar con los usuarios de ejemplo.

No quitaría el aislamiento entre empresas, la prueba de concurrencia ni el verificador de la cadena: son lo que diferencia el proyecto.

## Recomendación

Aceptar las dos. La primera es la que adelanta la demo. La segunda ahorra menos y tiene un coste real en lo que se enseña: si Keycloak te interesa por aprenderlo, mantenerlo no rompe el recorte.

Si se acepta algo, un PR escribe el ADR-014 (si toca) y actualiza el plan, la propuesta y el README. Hasta entonces no se tocan.
