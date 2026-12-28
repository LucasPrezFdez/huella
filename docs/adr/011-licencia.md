# ADR-011 · Licencia: MIT

- **Estado:** propuesta. La decide el usuario
- **Fecha:** 28-12-2026
- **Deciden:** el usuario

## Contexto y problema

El repositorio es público y no tiene licencia. Sin ella se aplica la ley de propiedad intelectual: [se puede leer, pero no usar, copiar ni modificar](https://choosealicense.com/no-permission/). El [ADR-012](012-datos-del-productor-y-del-emisor.md) pide además una licencia sin garantía, por si alguien intenta facturar con huella.

¿Con qué licencia se publica?

## Opciones consideradas

| Opción | Usarlo en un programa cerrado | Publicar los cambios | Garantía |
|---|---|---|---|
| **A. [MIT](https://choosealicense.com/licenses/mit/)** | Sí | No hace falta | Ninguna |
| B. [Apache 2.0](https://choosealicense.com/licenses/apache-2.0/) | Sí | No hace falta, pero hay que decir qué se ha cambiado | Ninguna. Incluye permiso sobre patentes |
| C. [AGPL 3.0](https://choosealicense.com/licenses/agpl-3.0/) | No | Obligatorio, también si se ofrece como servicio | Ninguna |
| D. Sin licencia | No | — | — |

## Decisión

Opción propuesta: **A**, porque es corta, cualquiera la conoce y excluye la garantía. El objetivo es que se lea el código, no protegerlo.

### Consecuencias

- Bien, porque cualquiera puede probar y reutilizar partes sin preguntar.
- Mal, porque alguien podría vender una copia. El valor del proyecto no está en venderlo.
- La licencia no cubre los ficheros de la AEAT de [`m0/aeat`](../../m0/aeat/README.md), que no son nuestros.
- El titular sería «Lucas Pérez Fernández», el mismo nombre que ya firma los commits.

### Confirmación

- El fichero `LICENSE` existe, y GitHub lo reconoce en la portada del repositorio.
