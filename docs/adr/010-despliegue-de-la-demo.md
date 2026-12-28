# ADR-010 · Despliegue de la demo: Cloud Run con PostgreSQL en Neon

- **Estado:** propuesta. La decide el usuario: hace falta una cuenta suya con tarjeta
- **Fecha:** 28-12-2026
- **Deciden:** el usuario

## Contexto y problema

El plan pide una demo pública en la que se entre en menos de un minuto desde el README. huella es una sola imagen de Docker que necesita unos 512 MB, y un PostgreSQL en el que se puedan crear dos roles: el dueño del esquema y el de la aplicación, sin privilegios ([ADR-004](004-aislamiento-entre-empresas.md)).

¿Dónde se despliega la demo?

## Factores de la decisión

- Menos de un minuto hasta entrar, también si la demo lleva días sin visitas.
- Coste: es un proyecto personal.
- Poco mantenimiento.
- Servidores en la Unión Europea.
- Que la base de datos no caduque.

## Opciones consideradas

Precios sin IVA, consultados el 28-12-2026 en las páginas oficiales. **No se ha desplegado ni medido nada.** Los tiempos marcados con «est.» son cálculos.

| Opción | Coste al mes | Si nadie la visita | Tarjeta |
|---|---|---|---|
| **A. [Cloud Run](https://cloud.google.com/run/pricing) y [Neon](https://neon.com/pricing), los dos gratis** | 0 $ dentro del cupo | Se apaga. Tarda de 10 a 20 s en volver (est.) | Google sí, Neon no |
| B. [Render](https://render.com/pricing) de pago | Unos 13,30 $ | Sigue encendida | Sí |
| C. [Hetzner CX23](https://www.hetzner.com/cloud/cost-optimized/) con Docker Compose | 5,99 € | Sigue encendida | Sin verificar |
| D. [Render gratis](https://render.com/docs/free) | 0 $ | Se apaga a los 15 minutos, y tarda alrededor de un minuto o más | Sin verificar |
| E. No desplegar | 0 $ | — | No |

## Decisión

Opción propuesta: **A**, porque es la única gratuita que cumple el minuto y cuya base de datos no caduca.

Lo prepara [`scripts/demo`](../../scripts/demo/) y se explica en [`demo.md`](../demo.md). No se ha desplegado nada.

- **Los dos roles se crean con SQL.** El que da Neon por defecto [se salta la Row-Level Security](https://neon.com/docs/manage/roles), así que la aplicación no lo usa.
- **Bélgica para Cloud Run y Fráncfort para Neon.** Cloud Run cobra más en Fráncfort ([nivel 2](https://cloud.google.com/run/docs/locations)).
- **Una sola instancia,** porque la sesión vive en la memoria ([ADR-014](014-inicio-de-sesion-con-spring-security.md)).
- **`SERVER_FORWARD_HEADERS_STRATEGY=native`,** para que el freno de intentos vea la dirección de quien visita la demo y no la del proxy. Solo se activa allí: sin un proxy delante, cualquiera podría inventarse su dirección.
- **GitHub no guarda ninguna clave.** Se identifica en Google con un permiso temporal que solo vale desde `main`, y las de la base de datos están en Secret Manager.
- **Una alerta de gasto de 1 €.** Avisa, pero no corta.
- **Los datos se vacían a mano,** repitiendo el guion. Si alguien abusa, habrá que automatizarlo.

### Consecuencias

- Bien, porque no cuesta nada mientras las visitas sean pocas.
- Mal, porque la primera visita espera, y quien vuelva más tarde tendrá que entrar otra vez.
- Mal, porque depende de dos proveedores.
- Mal, porque pide una tarjeta aunque no se gaste.

### Confirmación

- La CI ensaya la demo en cada cambio con 1 CPU, 1 GB y un PostgreSQL sin superusuario (`scripts/demo/ensayar.sh`). El 28-12-2026, en frío: 20 s de arranque y 1 s hasta ver las facturas. Falta sumar lo que añadan la red, Cloud Run y Neon.
- El flujo «Demo» espera a que se apague y entra. Falla si tarda más de un minuto.
- A mano: el freno distingue a dos visitantes. Google no documenta qué cabeceras pone su proxy, así que solo se sabrá allí.

## Pros y contras de las opciones

### B. Render de pago

- Bien, porque siempre responde al momento y no hay servidor que mantener.
- Mal, porque son unos 160 $ al año.

### C. Hetzner

- Bien, porque usa el mismo `compose.yml` y es lo más barato de lo que está siempre encendido.
- Mal, porque los parches, el certificado TLS y las copias son cosa nuestra.
- Mal, porque el día de la consulta su web daba todos los planes baratos por no disponibles.

### D. Render gratis

- Mal, porque no llega al minuto y la base de datos se borra a los 30 días.

### E. No desplegar

- Bien, porque `docker compose up` ya enseña lo mismo.
- Mal, porque exige Docker y unos minutos, y no cumple el criterio del plan.

## Descartadas antes

- Oracle Cloud Always Free: puede retirar la máquina si está ociosa siete días.
- Railway gratis: la primera visita puede dar un error 502 y no se elige la región.
- Fly.io: no se ha podido confirmar que deje crear los roles.
- Koyeb: su web no se ha podido consultar.
