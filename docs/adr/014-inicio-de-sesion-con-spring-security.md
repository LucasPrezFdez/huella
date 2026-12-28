# ADR-014 · Inicio de sesión: Spring Security con sesión en el servidor y los usuarios en la base de datos

- **Estado:** aceptada el 28-12-2026
- **Fecha:** 28-12-2026
- **Deciden:** el usuario y el asistente
- **Sustituye:** solo la parte de autenticación del [ADR-001](001-arquitectura-y-stack.md). El resto sigue vigente

## Contexto y problema

El ADR-001 eligió Keycloak solo para autenticar. Los roles por empresa ya estaban en la base de datos de huella. Para la 1.0.0, Keycloak es un contenedor más que configurar, desplegar y mantener en la demo, y no aporta nada al dominio.

¿Cómo inician sesión los usuarios en la 1.0.0?

## Opciones consideradas

- **A.** Keycloak, como en el ADR-001.
- **B.** Spring Security con sesión en el servidor y una cookie.
- **C.** Spring Security con un token JWT propio guardado en el navegador.

## Decisión

Opción elegida: **B**, porque quita un contenedor y deja la sesión, el cifrado de las contraseñas y la protección CSRF en manos de Spring Security, no de código propio.

- La cookie de sesión es `HttpOnly`, `Secure` y `SameSite`.
- Las contraseñas se guardan con el `DelegatingPasswordEncoder`.
- Las peticiones de escritura llevan token CSRF.
- La sesión cambia de identificador al entrar y deja de valer al salir.
- Un usuario que no existe y una contraseña mala dan la misma respuesta, y varios fallos seguidos frenan los siguientes.
- La pertenencia y el rol se leen en cada petición: quitar el acceso tiene efecto en la siguiente.

Quedan fuera el registro de usuarios, la recuperación de la contraseña y el segundo factor.

### Consecuencias

- Bien, porque la demo y el Compose tienen un contenedor menos.
- Bien, porque el navegador nunca ve un token que JavaScript pueda robar.
- Bien, porque volver a un proveedor OIDC solo cambiaría el inicio de sesión.
- Mal, porque huella guarda contraseñas, aunque solo sean las de los usuarios de la demo.
- Mal, porque en una aplicación de empresa se espera un proveedor de identidad.
- Mal, porque la sesión vive en la memoria de un proceso: con dos instancias habría que compartirla.

### Confirmación

Los criterios de aceptación del issue de inicio de sesión, cada uno con su test.

## Más información

- [`m1/recorte-v1.md`](../m1/recorte-v1.md): la propuesta de la que sale esta decisión.
