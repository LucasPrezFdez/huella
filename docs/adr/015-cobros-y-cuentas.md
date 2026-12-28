# ADR-015 · Cobros, inicio y cuentas

- **Estado:** propuesta
- **Fecha:** 28-12-2026
- **Decide:** el usuario, al fusionar o no el PR que lo trae
- **Amplía:** el [ADR-014](014-inicio-de-sesion-con-spring-security.md), que dejaba fuera el alta de usuarios, y la [propuesta](../propuesta.md#fuera-de-alcance), que dejaba fuera los cobros

## Contexto y problema

huella emitía facturas, pero no se podía usar en el día a día: no decía quién debe dinero, y para añadir una empresa o una persona había que escribir en la base de datos.

¿Qué se añade para que sea una aplicación completa sin convertirla en un programa de contabilidad?

## Factores de la decisión

- Una factura emitida y sus registros no cambian (ADR-007). Un cobro sí se puede haber anotado mal.
- El aislamiento entre empresas (ADR-004) vale también para las consultas de resumen.
- La demo es pública, y sus tres usuarios de ejemplo los comparte todo el mundo.

## Opciones consideradas

- **A.** Marcar la factura como cobrada, con una columna.
- **B.** Una tabla de cobros aparte y el saldo calculado en una vista.
- **C.** Guardar el saldo en la factura y actualizarlo con cada cobro.

## Decisión

Opción elegida: **B**, porque admite pagos por partes, no toca la factura y el saldo no puede quedar desfasado.

**Cobros**

- La rectificativa no se cobra aparte: ajusta el saldo de la factura que corrige. Si ya estaba pagada, sale «Por devolver».
- Al anotar un cobro se bloquea la factura: dos a la vez no suman más de lo que se debe.
- Un cobro se puede quitar, y queda en la auditoría. Una factura con cobros no se anula.
- El plazo de pago es opcional y se fija en el borrador. Las series de pruebas no cuentan.
- Las vistas `saldo` y `facturado_mes` llevan `security_invoker`, para que la RLS se aplique a quien consulta y no al dueño.

**Cuentas**

- Quien administra una empresa puede dar de alta otra. Nace con sus series, para poder facturar.
- Un administrador crea usuarios con una contraseña inicial. Cada uno cambia la suya, y para eso hace falta la de ahora.
- Las contraseñas tienen al menos 10 caracteres y como mucho 72 bytes, que es lo que mira bcrypt.
- En la demo no se cambia la contraseña de los usuarios compartidos, y los correos nuevos acaban en `@ejemplo.test`.

Siguen fuera la contabilidad, los presupuestos, la conciliación con el banco, el registro abierto a cualquiera, la recuperación de la contraseña por correo y el segundo factor.

### Consecuencias

- Bien, porque el inicio dice de un vistazo qué se ha facturado y qué falta por cobrar.
- Bien, porque anular un cobro no afecta a la cadena de registros.
- Mal, porque el administrador conoce la contraseña inicial hasta que la persona la cambia.
- Mal, porque al cambiar la contraseña no se cierran las otras sesiones abiertas de esa persona: caducan a los 30 minutos sin uso.

### Confirmación

`CobrosTest`, `CuentasTest`, `AislamientoTest` con las rutas nuevas y los recorridos de `web/e2e/gestion.spec.ts`.
