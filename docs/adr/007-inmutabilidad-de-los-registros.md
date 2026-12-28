# ADR-007 · Inmutabilidad: permisos, un trigger y un sello interno encadenado que cubre el registro entero

- **Estado:** propuesta. Se acepta al fusionar el PR que la implementa
- **Fecha:** 28-12-2026, al empezar el M2
- **Deciden:** el usuario y el asistente

## Contexto y problema

- El RD 1007/2023, art. 8, pide que los registros de facturación sean íntegros, inalterables y trazables, y que el sistema detecte cualquier alteración.
- La huella oficial solo cubre ocho campos del alta y cinco de la anulación ([especificación de la huella v0.1.2](https://www.agenciatributaria.es/static_files/AEAT_Desarrolladores/EEDD/IVA/VERI-FACTU/Veri-Factu_especificaciones_huella_hash_registros.pdf), §3). Quien cambie el destinatario, el desglose o el bloque `SistemaInformatico` no la rompe.
- El criterio de cierre del M2 es más estricto: el verificador tiene que detectar un cambio en **cualquier** campo de cualquier registro.

¿Cómo se impide cambiar un registro y cómo se detecta si alguien lo consigue?

## Factores de la decisión

- Que la garantía esté en la base de datos y no solo en el código Java.
- Detectar cambios en todos los campos, no solo en los de la huella oficial.
- Poder explicar qué protege y qué no.

## Opciones consideradas

- **A.** Solo permisos: `huella_app` tiene `SELECT` e `INSERT`.
- **B.** Permisos y un trigger que rechaza `UPDATE`, `DELETE` y `TRUNCATE`.
- **C.** B y, además, un sello interno encadenado sobre el registro entero.
- **D.** Firma electrónica de cada registro.

## Decisión

Opción elegida: **C**, porque los permisos y el trigger impiden el cambio por las vías normales, y el sello detecta lo que alguien cambie saltándoselos.

- **Permisos:** `huella_app` solo tiene `SELECT` e `INSERT` en `registro`.
- **Trigger:** rechaza `UPDATE`, `DELETE` y `TRUNCATE` para todos, también para `huella_owner`. Solo se lo salta quien lo desactive a propósito.
- **El XML es el registro.** Se guarda el texto exacto que se generó. Las columnas de al lado (número, fecha, huella) son copias para buscar.
- **El sello:** `SHA-256(sello anterior + todas las columnas + XML)`. Es interno de huella: no va en el XML ni sustituye a la huella oficial.
- **La cabeza de la cadena** guarda cuántos registros hay y el último sello. Así se detecta que falta el último registro.
- **El XML se valida contra el XSD antes de guardarlo.** Si no es válido, la emisión entera se deshace: un registro inalterable no se puede arreglar después.

### Consecuencias

- Bien, porque cambiar un registro exige ser administrador de PostgreSQL y desactivar el trigger, y aun así se detecta.
- Bien, porque el verificador recalcula la huella a partir del XML, así que también detecta columnas que no cuadran con él.
- Mal, porque **no detecta a quien reescriba la cadena entera**: con acceso total se pueden recalcular todas las huellas, los sellos y la cabeza. Le pasa a cualquier cadena que vive en un solo sitio, también a la oficial. Lo que lo evita es que otro tenga una copia, y eso es lo que hace el envío a la AEAT (1.1.0).
- Mal, porque validar contra el XSD alarga cada emisión y ocurre con la cadena bloqueada.
- Mal, porque un registro de prueba tampoco se puede borrar. Para empezar de cero se borra la base de datos entera.

### Confirmación

- Un test altera cada columna y cada texto del XML de un registro con un superusuario y el trigger desactivado. El verificador lo detecta siempre.
- Otro borra el último registro y uno intermedio.
- Otro comprueba que `huella_app` y `huella_owner` no pueden modificar, borrar ni vaciar la tabla.

## Pros y contras de las opciones

- **A.** Bien, porque es lo más simple. Mal, porque una migración o el dueño del esquema pueden cambiar un registro sin querer.
- **B.** Bien, porque para también al dueño. Mal, porque si alguien se lo salta, la huella oficial no detecta la mayoría de los campos.
- **C.** Bien, porque detecta cualquier campo. Mal, porque añade un segundo *hash* que hay que explicar.
- **D.** Bien, porque es lo que pide el reglamento fuera de la modalidad VERI\*FACTU. Mal, porque necesita un certificado, y el proyecto no usa ninguno (ADR-002).

## Más información

- [`plan.md`](../plan.md), criterios del M2, y [`m0-validacion.md`](../m0-validacion.md).
- ADR-004 (los dos roles) y ADR-013 (la cadena).
