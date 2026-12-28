# ADR-001 · Arquitectura y stack: monolito modular en Java 25 y Spring Boot, PostgreSQL, Angular fino y Keycloak solo para autenticar

- **Estado:** aceptada el 14-12-2026. La parte de autenticación está sustituida por el [ADR-014](014-inicio-de-sesion-con-spring-security.md)
- **Fecha:** 14-12-2026, al cerrar el punto 7 del M0
- **Deciden:** el usuario y el asistente

## Contexto y problema

huella es un proyecto de portfolio: una aplicación de facturación multiempresa que genera los registros VERI\*FACTU y los envía a un simulador del servicio de la AEAT (ADR-002: sin certificado, no se envía a la AEAT real). Lo hace una persona. La [propuesta](../propuesta.md) planteaba un stack provisional, y el M0 lo ha contrastado con tres cosas:

- **El mercado** (punto 7, [`m0/07-tecnologias.md`](../m0/07-tecnologias.md)): 20 ofertas de desarrollo publicadas entre el 21-11 y el 14-12-2026.
  - Java aparece en 7 y Spring o Spring Boot en 4.
  - SQL es lo más pedido: 8 explícitas y 2 genéricas.
  - REST aparece en 5 y Git en 7.
  - Keycloak u OIDC, en ninguna. JPA y jOOQ, en ninguna.
  - Angular en 1, React en 2, Docker en 1, la nube en 4 y el inglés en 6.
- **El dominio** (puntos 2 a 5):
  - Hay que hablar SOAP 1.1 con certificado.
  - Hace falta una cadena por empresa con bloqueo de fila y numeración sin huecos.
  - Los registros solo se añaden y las empresas tienen que estar aisladas.
  - El cálculo es exacto, con ±10 € de tolerancia en la AEAT, pero hay que acertar.
- **Lo que ya existe** (punto 6): [lacre](https://github.com/manuel-umu/lacre) ya usa Java 25, Spring Boot 4, Spring Modulith y PostgreSQL para la parte de los registros. huella tiene que diferenciarse en la aplicación, no en el stack.

El equipo de desarrollo es Windows 11, con Git, Node 24 y gh. No hay JDK, Maven, Docker ni PostgreSQL.

¿Con qué arquitectura y qué stack se construye huella?

## Factores de la decisión

- **Uso real en empresas:** tecnologías que se piden para construir software de gestión.
- **El dominio manda en lo técnico:** transacciones, bloqueos de fila, solo inserción y SOAP.
- **Lo hace una persona:** un despliegue, pocas piezas y todo se arranca con un comando.
- **Demostrable en un minuto:** la demo tiene que funcionar sin instalar nada (M4).
- **Calidad demostrable:** tests que se puedan enseñar (Testcontainers, propiedades, contrato).

## Opciones consideradas

- **Arquitectura:** un monolito modular (Spring Modulith) o servicios separados (facturación, registros y envío).
- **Back-end:** Java 25 con Spring Boot, Kotlin con Spring Boot, o C# con .NET.
- **Front-end:** Angular, React, o solo la API y Swagger UI.
- **Autenticación:** Keycloak (OIDC) con Spring Security como servidor de recursos, Spring Authorization Server, o usuarios y sesiones propios con Spring Security.

## Decisión

Opción elegida: **un monolito modular con Java 25 y Spring Boot, PostgreSQL, una interfaz Angular fina y Keycloak solo para autenticar**, porque:

- cubre lo que más se pide en la muestra (Java, Spring Boot, SQL, REST y Git);
- resuelve el dominio sin piezas de más;
- cabe en una persona.

- **Arquitectura:** monolito modular con Spring Modulith. Los módulos son:
  - `empresas` (empresas, usuarios y roles);
  - `catalogo` (clientes y productos);
  - `facturacion` (series, numeración y facturas);
  - `registro` (cadena, huella e inmutabilidad);
  - `remision` (*outbox*, envío, simulador y cliente real);
  - `documentos` (PDF y QR);
  - `auditoria`.

  Se comunican con eventos de aplicación de Spring Modulith y un test de arquitectura vigila sus dependencias. Los microservicios no aportan nada a este tamaño: solo 3 de las 20 ofertas los nombran. El README explicará por dónde se separaría cada módulo.
- **Back-end:** Java 25 (LTS) y Spring Boot 4, en la última versión estable cuando se cree el proyecto en el M1. Build con Maven y su *wrapper* (`mvnw`), para no depender de una instalación global.
- **Datos:** PostgreSQL y Flyway. El acceso a datos (JPA o jOOQ) se decide en el ADR-003. El aislamiento entre empresas (filtro o Row-Level Security), en el ADR-004.
- **API:** REST con OpenAPI. La API es el contrato del front-end y de los tests.
- **Autenticación y autorización:**
  - **Keycloak (OIDC) solo autentica.**
  - La aplicación es un servidor de recursos OAuth2 con Spring Security.
  - La **pertenencia a cada empresa y el rol en ella viven en la base de datos de huella**, no en Keycloak. Así el rol por empresa se puede probar con un test por endpoint y no depende de la configuración del *realm*.
  - Keycloak es una pieza acotada: un *realm* exportado en el repositorio y arrancado con Docker Compose.
- **Front-end:** Angular, fino. Las pantallas son las del M4, sin librería de estado. La muestra no da ganador entre Angular (1 oferta) y React (2), y Angular ya lo he usado.
- **Integración con la AEAT:** el cliente SOAP se genera a partir del WSDL (ADR-008), detrás del puerto del ADR-002.
- **PDF y QR:** Apache PDFBox y ZXing. *Elegido en el M2:* PDFBox tiene licencia Apache 2.0 y trae una fuente con licencia libre que se puede incrustar en el PDF.
- **Tests:**
  - JUnit 5 y Testcontainers (PostgreSQL real);
  - WireMock y el simulador para la AEAT;
  - jqwik para la cadena y los totales;
  - ArchUnit o los tests de Spring Modulith para los módulos;
  - Playwright con axe para la interfaz.
- **Local, CI y despliegue:**
  - Docker Compose con la aplicación, PostgreSQL, Keycloak y el simulador.
  - GitHub Actions y una imagen en GitHub Container Registry.
  - La demo se despliega en un proveedor de nube (ADR-010). Que 4 ofertas pidan nube lo convierte en un objetivo, no en un extra.

### Consecuencias

- Bien, porque el núcleo coincide con lo que más se pide en la muestra: Java, Spring Boot y SQL.
- Bien, porque un solo despliegue y una sola base de datos permiten transacciones que abarcan la factura, el registro y el *outbox*, que es lo que exige la cadena.
- Bien, porque con los roles en la base de datos el aislamiento entre empresas se prueba sin Keycloak, y Keycloak se podría cambiar por otro proveedor OIDC sin tocar el dominio.
- Mal, porque comparte stack con lacre. La diferencia tiene que verse en la capa de aplicación y en el README (propuesta, «Qué existe ya»).
- Mal, porque Keycloak no lo pide ninguna oferta de la muestra. Se queda porque autenticar con un proveedor estándar es lo correcto en una aplicación de empresa, pero no hay que gastar mucho tiempo en él ni venderlo como «lo que piden».
- Pendiente: instalar, antes del M1, un JDK 25 y un motor de contenedores para Docker Compose y Testcontainers (Docker Desktop o equivalente, sobre WSL 2). Hoy no hay ninguno de los dos, y `wsl --status` falla.
- Pendiente: el ADR-003 (JPA o jOOQ). La muestra no nombra ninguno. Spring Data JPA es lo habitual en Spring Boot y jOOQ da más control sobre los bloqueos; se decide en el M1 con un prototipo de la numeración.
- Pendiente: el README en inglés y en castellano (M4). El inglés aparece en 6 de las 20 ofertas.

### Confirmación

- El M1 arranca con `docker compose up` (criterio de cierre del M1).
- Un test de Spring Modulith o de ArchUnit falla si un módulo usa clases internas de otro.
- Un test por endpoint comprueba que ningún usuario lee ni modifica datos de otra empresa (criterio del M1). No depende de Keycloak: el token se simula.
- Antes del M4 se repite el recuento del punto 7 con ofertas nuevas, y si el mercado ha cambiado se escribe un ADR que sustituya a este.

## Pros y contras de las opciones

### Monolito modular

- Bien, porque transacciones, despliegue y depuración son simples.
- Bien, porque los límites entre módulos se pueden comprobar con tests.
- Mal, porque no demuestra experiencia con microservicios, que piden 3 de las 20 ofertas.

### Servicios separados

- Bien, porque se parecen a lo que piden algunas consultoras (microservicios y Kafka).
- Mal, porque partir la factura, el registro y el envío en servicios distintos obliga a sagas para algo que en el monolito es una transacción. Para una persona es mucho más trabajo.

### Java 25 y Spring Boot

- Bien, porque es lo que más se pide en la muestra.
- Bien, porque el ejemplo de la huella de la AEAT está en Java.
- Mal, porque es el mismo stack que lacre.

### Kotlin con Spring Boot

- Mal, porque ninguna oferta de la muestra lo pide.

### C# y .NET

- Bien, porque lo piden 2 ofertas y existe una librería de referencia (mdiago/VeriFactu).
- Mal, porque se pide menos que Java.

### Angular

- Bien, porque ya lo he usado.
- Mal, porque la muestra no confirma que «lo piden las consultoras», como decía la propuesta.

### React

- Bien, porque aparece en 2 ofertas.
- Mal, porque la muestra no da una ventaja clara frente a Angular.

### Solo la API y Swagger UI

- Bien, porque ahorra mucho trabajo.
- Mal, porque nadie puede probar la demo en un minuto sin interfaz, y eso es un objetivo del proyecto.

### Keycloak solo para autenticar

- Bien, porque es un proveedor OIDC estándar y se arranca en Docker Compose.
- Bien, porque la aplicación no guarda contraseñas.
- Mal, porque ninguna oferta lo pide y añade un contenedor más.

### Spring Authorization Server

- Mal, porque es montar un servidor de autorización, que no es el objetivo del proyecto.

### Usuarios y sesiones propios

- Bien, porque es lo más simple.
- Mal, porque en una aplicación de empresa se espera un proveedor de identidad.

## Más información

- [`propuesta.md`](../propuesta.md): «Stack propuesto», «Retos técnicos» y «Qué existe ya».
- [`m0-validacion.md`](../m0-validacion.md), puntos 6 y 7, y los anexos [`m0/07-tecnologias.md`](../m0/07-tecnologias.md) y [`m0/06-soluciones-existentes.md`](../m0/06-soluciones-existentes.md).
- Relacionados:
  - ADR-002 (entorno de pruebas y simulador);
  - ADR-003 (acceso a datos);
  - ADR-004 (aislamiento entre empresas);
  - ADR-008 (cliente SOAP);
  - ADR-010 (despliegue de la demo).
