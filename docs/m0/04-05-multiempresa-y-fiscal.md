# M0 · Puntos 4 y 5: encadenamiento con varias empresas y subconjunto fiscal

> Anexo del M0, escrito el 14-12-2026. Lo que aquí es «la carpeta de trabajo» o `<trabajo>\…` eran las descargas de ese día, que no se conservan. Lo que hace falta para seguir está en [`m0/`](../../m0/). El resumen y las decisiones están en [`m0-validacion.md`](../m0-validacion.md).

Fecha: 14-12-2026. **Verificado**: abrí y leí la fuente. **Según la búsqueda**: sale de resultados de búsqueda o de una fuente no oficial que no he podido contrastar.

Las descargas están en `<trabajo>\descargas\` (una carpeta por descarga, de `01-` a `22-`). No he tocado nada en la carpeta `huella`.

---

## 0. Hallazgos previos que afectan a `fuentes.md`

### 0.1 Las preguntas frecuentes tienen versión nueva y **han cambiado de número**

- El índice de la AEAT (verificado hoy) dice: «Preguntas frecuentes de empresas de desarrollo (actualizado 14-12-2026)», 780 KB.
- La URL de `fuentes.md` (`www.agenciatributaria.es/static_files/.../FAQs-Desarrolladores.pdf`) **todavía sirve la v1.3**: `Last-Modified: 10-12-2025`, 691.549 bytes, portada «Versión 1.3», pie «4 de diciembre de 2025». Parece una caché.
- La misma ruta en `https://sede.agenciatributaria.gob.es/static_files/AEAT_Desarrolladores/EEDD/IVA/VERI-FACTU/FAQs-Desarrolladores.pdf` sirve la **v1.4**: `Last-Modified: 14-12-2026 11:55:53 GMT`, 797.093 bytes, 52 páginas, pie «14 de diciembre de 2026». **Verificado**. Es la que uso.
- Cambio declarado en la v1.4: «Como consecuencia de la entrada en vigor del Real Decreto-ley 43/2026, de 24 de noviembre, se cambian aquellas respuestas que incluyeran las fechas de obligatoriedad […] (nuevo plazo 06/10/2028)».
- He comparado palabra por palabra el texto de la v1.3 y la v1.4. Solo cambian la portada y el historial, el apartado «Periodo transitorio», la nº 1 (antes nº 2) y una fecha de la nº 13 (antes nº 14): «28/02/2027» pasa a «28/11/2028». **El texto de las preguntas que importan aquí es idéntico.**
- **Renumeración:** en la v1.4 «Periodo transitorio» ya no lleva número, así que todas bajan uno. El historial de cambios de la v1.4 sigue citando los números antiguos (nº 4, 5, 22, 27).

| Tema | v1.3 (la que cita `m0-validacion.md`) | v1.4 (14-12-2026) |
|---|---|---|
| Cómo identificar un SIF. Nº de instalación. SIF con más de una facturación | nº 4 | **nº 3** |
| Arquitecturas de los SIF | nº 5 | **nº 4** |
| Prohibición de numeración duplicada | nº 6 | nº 5 |
| SIF para múltiples usuarios: visualización | nº 7 | nº 6 |
| Borradores, proformas, facturas de prueba | nº 11 | **nº 10** |
| Chequeo automático del encadenamiento (art. 7.i) | nº 15 | nº 14 |
| Representación. Convenio de colaboración 17 | nº 16 | nº 15 |
| Errores al facturar: rectificaciones, anulaciones, subsanaciones | nº 17 | **nº 16** |
| Rappels y rectificación | nº 19 | nº 18 |
| Concepto «importe total» | nº 20 | **nº 19** |
| Facturas en sustitución de simplificadas (F3) | nº 27 | nº 26 |

En estas notas cito «nº X (v1.4)» y, entre paréntesis, el número de la v1.3.

### 0.2 El aplazamiento a 2028 ya está publicado

- **Verificado en el BOE:** el texto consolidado del RD 1007/2023 ([BOE-A-2023-24840](https://www.boe.es/buscar/act.php?id=BOE-A-2023-24840), «Última actualización, publicada el 25/11/2026, en vigor a partir del 26/11/2026») recoge la nueva disposición final cuarta, modificada por la disposición final 1 del **Real Decreto-ley 43/2026, de 24 de noviembre** ([BOE-A-2026-24701](https://www.boe.es/buscar/doc.php?id=BOE-A-2026-24701), publicado el 25-11-2026, en vigor el 26-11-2026). Ya no hay dos fechas (sociedades y resto). Todos los obligados del art. 3.1 deben estar adaptados «cuando se produzca el transcurso del plazo previsto en la letra b) del apartado 1 de la disposición final cuarta del Real Decreto 238/2026, de 25 de marzo», que es el de la factura electrónica entre empresas.
- **Verificado en la AEAT** ([Novedades de normativa 2026](https://sede.agenciatributaria.gob.es/Sede/iva/novedades-iva/novedades-normativa-2026.html), actualizada el 26-11-2026) y en la FAQ v1.4 (nº 1): «antes del 6 de octubre de 2028».
- **No verificado:** el RD 238/2026 en sí (no lo he leído) ni la convalidación del RD-ley 43/2026 por el Congreso. La ficha del BOE no muestra referencias posteriores. Hay precedente de que se caiga: el RD-ley 26/2026 fue derogado por el Congreso (Resolución de 2-10-2026, según las notas del texto consolidado de la Ley del IVA).
- Consecuencia para `propuesta.md`: el párrafo «Tras el Real Decreto-ley 15/2025…» y la fila de riesgos sobre «el aplazamiento a 2028» se quedan desfasados.

### 0.3 Otros documentos

- **Orden HAC/1177/2024** ([BOE-A-2024-22138](https://www.boe.es/buscar/act.php?id=BOE-A-2024-22138)): el texto consolidado dice «Última actualización, publicada el 28/10/2024», es decir, sin modificaciones. **Verificado.** Las tablas del anexo son imágenes. He descargado y leído las del bloque 1 «Cabecera», el bloque 3 «RegistroAlta» (seis imágenes) y el bloque 6 «SistemaInformatico» (dos imágenes).
- **Validaciones y errores v1.2.2, 08-04-2026** ([PDF](https://www.agenciatributaria.es/static_files/AEAT_Desarrolladores/EEDD/IVA/VERI-FACTU/Validaciones_Errores_Veri-Factu.pdf), `Last-Modified 08-04-2026`, 28 páginas). **Verificado** en los apartados que cito. No es una lectura completa: el punto 2 del M0 sigue pendiente.

---

## A. Encadenamiento con varias empresas (punto 4)

### A.1 Qué dice la norma

**Orden HAC/1177/2024, art. 2** (verificado, literal): «En caso de que un mismo sistema informático pueda ser usado por varios obligados tributarios […], se deberá comportar como si fueran sistemas informáticos independientes para cada obligado tributario gestionado y, en particular, en lo concerniente a los siguientes aspectos:

- a) Deberá realizar de forma separada la gestión de los registros de facturación […] de cada obligado tributario […].
- b) **Deberá generar cadenas independientes de registros de facturación** y, en su caso, de evento **para cada obligado tributario** […].
- c) Deberá permitir el funcionamiento como sistema informático «VERI\*FACTU» de forma independiente para cada obligado tributario.
- d) Deberá visualizar, claramente y en todo momento, la información identificativa del obligado tributario al que corresponde la operativa […]. Además, en el caso de que efectivamente esté soportando la facturación de más de un obligado tributario, independientemente del estado operativo en que se encuentren, bien sea de alta, de baja o cualquier otro, deberá indicarlo con algún mensaje explicativo […].»

**Orden, art. 7.c** (verificado): «Para un determinado obligado tributario, cada sistema informático producirá **una única cadena** de registros de facturación, es decir, todos los registros de facturación de un mismo obligado tributario generados por un mismo sistema informático deberán formar parte de la misma cadena.»

**Orden, art. 7.d:** la cadena contiene tanto las altas como las anulaciones.

**Orden, art. 7.b:** el primer registro «desde su instalación o puesta en marcha inicial» se identifica como primero de la cadena. En el anexo, el campo `Encadenamiento/PrimerRegistro` vale «S».

**Orden, anexo, bloque 3, `RegistroAnterior/IDEmisorFactura`** (verificado, imagen 22138_14945628_5): el NIF del registro anterior se incluye «para completar la identificación de la factura […] en casos excepcionales y puntuales en los que no coincida con el actual, como al cambiar en un momento dado el NIF tras fusiones, absorciones, etc.». Esto confirma que la cadena es del obligado tributario.

**RD 1007/2023 (RRSIF), art. 7.a, párrafo tercero** (verificado): «Podrá utilizarse un mismo sistema informático […] por parte de diversos obligados tributarios […] siempre que los registros de facturación de cada obligado tributario se encuentren diferenciados y se cumplan los requisitos exigidos en este Reglamento por separado para cada uno de los obligados tributarios.» El mismo artículo exige cumplir el RGPD y la LOPDGDD si se tratan datos personales.

**FAQ nº 3 (v1.4) [nº 4 v1.3]** (verificado):

- Un SIF se identifica por «Id.OEF (NIF) + Id.SIF + NºInstalación». «Un cambio en dicha versión […] no significa que el SIF pase a ser otro SIF.»
- Id.SIF: «Código de 2 posiciones dado por cada fabricante a su producto SIF». Su unicidad global se consigue junto con el NIF del fabricante del bloque `SistemaInformatico`.
- Nº de instalación: «no puede repetirse nunca». Si se formatea el equipo y se reinstala, la nueva instalación lleva otro número. Valores recomendados: un *timestamp* de la instalación (al menos fecha, hora, minuto y segundo) o un número secuencial que no se repita nunca entre instalaciones de ese OEF.
- «Si se utiliza un SIF que permite llevar distintas facturaciones, como contempla el artículo 7.a) del RRSIF, **cada una de esas facturaciones distintas (sean de distintos OEF o del mismo OEF pero de distintos centros de facturación independientes, como tiendas) debe tener un nº de instalación propio** y distinto al resto (pasado, presente o futuro) porque se consideran SIF independientes, como si fueran “SIF virtuales”.»
- `IndicadorMultiplesOT` en SaaS: «deberá calcularse de forma independiente por cada usuario del SIF SaaS (no a nivel global del SIF SaaS) y se informará con “S” en todos los registros […] de aquellos usuarios que tengan creadas más de una facturación en el SIF SaaS, independientemente del estado de dichas facturaciones (alta, baja…) y de si son de igual o de distinto OEF». Si el usuario solo tiene una facturación, vale «N».

**FAQ nº 2 (v1.4) [nº 3 v1.3], nota aclaratoria:** «un SIF "multiOT" debe cumplir los requisitos individualmente para cada obligado tributario (OT/OEF) que gestione dentro de él».

**FAQ nº 4 (v1.4) [nº 5 v1.3], arquitecturas** (verificado):

- Las arquitecturas mixtas (TPV con *backoffice*, varios componentes) son válidas si la conexión es «indefectible y necesaria», inmediata y sin alteraciones.
- No pueden quedar facturas sin registro ni registros sin factura. En VERI\*FACTU tampoco «RF generados sin remitir».
- El registro debe estar producido al expedir la factura (RRSIF art. 9: «de forma simultánea o inmediatamente anterior»).
- No tiene nada específico sobre varias empresas. Lo útil para el diseño es la exigencia de que no queden huérfanos, que respalda el patrón *outbox* de `propuesta.md`.

**FAQ nº 6 (v1.4) [nº 7 v1.3]:** para cumplir el art. 2.d basta mostrar «cualquier dato que lo identifique unívocamente», como la razón social, el NIF o un código.

**FAQ nº 14 (v1.4) [nº 15 v1.3]:**

- Basta con que el sistema «SOLO admita la generación de los RFs por el orden cronológico en que se encolen», es decir, en el mismo orden en que se expiden las facturas.
- En NO VERI\*FACTU, si el registro anterior está mal, se guarda un evento y se avisa, «pero será preciso generar el siguiente RF, ya que la facturación por este motivo NUNCA debe interrumpirse».

**FAQ nº 15 (v1.4) [nº 16 v1.3] y Orden art. 5:** para remitir registros de otro obligado hace falta colaboración social (Convenio 17 para empresas de software) o apoderamiento.

**Orden, anexo, bloque 1 «Cabecera»** (verificado, imagen 22138_14945626_1): `ObligadoEmision` es un solo `NombreRazon` y un solo `NIF`. **Cada envío es de un único obligado.** También existen `Representante` y `RemisionVoluntaria/Incidencia`, este último para envíos retrasados por una incidencia técnica.

**Orden, art. 3** (verificado, importante para `propuesta.md`): en los sistemas VERI\*FACTU, «en tanto actúen como «VERI\*FACTU», no les serán de aplicación los artículos 6.b), 6.c), 6.d), 6.e), 6.f), 7.f), 7.h), 7.i), 7.j), 8 y 9 de esta orden». Por tanto:

- **la comprobación del art. 7.i que cita `propuesta.md` no es obligatoria en modo VERI\*FACTU**;
- tampoco lo son el verificador de la cadena entera (6.e), la navegación por la cadena (7.h) ni la conservación (8).

El proyecto puede hacerlo igualmente, porque es buena práctica, pero conviene citarlo como voluntario. Sí es obligatorio en NO VERI\*FACTU (FAQ nº 14), que es la parte que queda para «después».

### A.2 Recomendación: una cadena por empresa

**Recomendación:** cada empresa de `huella` es un obligado tributario y un «SIF virtual» con su propio `NumeroInstalacion` y **su propia y única cadena**. La clave de la cadena es *(empresa, instalación)*, y en la v1 hay una sola instalación activa por empresa.

- **Motivo:** Orden art. 2.b («cadenas independientes […] para cada obligado tributario») y art. 7.c («una única cadena» por obligado y sistema). RRSIF art. 7.a. FAQ nº 3 (v1.4): cada facturación de un OEF distinto es un SIF independiente con su número de instalación.
- **Varias series:** no parten la cadena. Todas las series de una empresa (ordinarias, simplificadas, rectificativas, de pruebas) van **en la misma cadena**, en orden cronológico de generación (Orden art. 7.a y 7.c). Las series son cosa de la numeración (RD 1619/2012 art. 6.1.a), no del encadenamiento.
- **Varios puntos de emisión de la misma empresa:**
  - Si todos pasan por el mismo *backoffice* que genera los registros, siguen en la misma cadena (FAQ nº 4, arquitectura TPV más *backoffice*). En `huella` es lo natural: el servidor genera todos los registros.
  - Solo si un punto se configurara como «centro de facturación independiente» sería otro SIF virtual, con otro `NumeroInstalacion` y otra cadena (FAQ nº 3).
  - **Para la v1:** una facturación por empresa. Las series por establecimiento sí se permiten, pero comparten cadena. Los centros independientes quedan **fuera de alcance**.
- Si alguna vez cambia el número de instalación de una empresa (reinstalación o *reset*), empieza una cadena nueva con `PrimerRegistro = S`.

### A.3 Bloque `SistemaInformatico`: qué va en cada registro y con qué valores

Va **en cada registro de alta y de anulación** (Orden, anexo, bloque 3: `SistemaInformatico` obligatorio. RRSIF arts. 10.1.o y 11.2.f). **No entra en la huella** de las altas y anulaciones (Orden art. 13.1.a y b), solo en la de los eventos (13.1.c). Por eso cambiar la versión no rompe la cadena.

| Campo (Orden, anexo §2.6, verificado) | Formato | Regla | Valor propuesto en `huella` |
|---|---|---|---|
| `NombreRazon` | Alfanumérico (120) | Nombre o razón social del **productor** del SIF. Si hay varios productores, el del componente principal (nota del bloque) | Nombre del productor. **Por configuración y fuera del repositorio** (ver A.5) |
| `NIF` (o `IDOtro`) | FormatoNIF (9) | NIF del productor. Validaciones §3.1.5: NIF o `IDOtro`, uno de los dos. No se admite `IDType 07` | NIF del productor. **Secreto de configuración**, nunca en el repo |
| `NombreSistemaInformatico` | Alfanumérico (30) | Obligatorio en alta y anulación | `huella` |
| `IdSistemaInformatico` | Alfanumérico (2) | Distingue los SIF del mismo productor. Validaciones §3.1.5: «las dos posiciones, cada una […] una letra mayúscula, excepto la Ñ, o un dígito numérico». No puede coincidir con otro sistema del mismo productor (Orden art. 15.1.b) | Por ejemplo `HU`. Se fija una vez y no se cambia |
| `Version` | Alfanumérico (50) | Versión que se ejecuta | La versión de la *build* (por ejemplo, la de Maven o la etiqueta de git: `0.1.0`). Sale del artefacto, no se escribe a mano |
| `NumeroInstalacion` | Alfanumérico (100) | Distinto de cualquier otra instalación «pasada, presente o futura» del OEF | **Uno por empresa**, generado al darla de alta y nunca reutilizado. Recomiendo un UUIDv7 (lleva *timestamp* y no se repite aunque se reinicie la base) o el formato de la FAQ: *timestamp* más secuencial |
| `TipoUsoPosibleSoloVerifactu` | L4 (S/N) | «S» si solo puede funcionar como VERI\*FACTU. Obligatorio en alta y anulación | **`S`** en la v1. Si se añade la modalidad NO VERI\*FACTU pasa a «N», y entonces el registro de eventos es obligatorio (FAQ nº 14, nota 1: SIF «DUAL») |
| `TipoUsoPosibleMultiOT` | L4 | «S» si permite llevar varios obligados. Obligatorio en alta y anulación | **`S`** (es multiempresa por diseño) |
| `IndicadorMultiplesOT` | L4 | «S» si en el momento de generar el registro soporta más de un obligado, «independientemente de su estado operativo (alta, baja...)». Lo calcula el sistema, «no pudiendo […] ser introducido directamente por el usuario ni cambiado por él» | **Calculado** en la transacción que genera el registro: «S» si la instalación contiene más de una empresa, contando las dadas de baja. En la demo siempre será «S». Matiz de la FAQ nº 3 para SaaS («por cada usuario»): como `huella` no tiene una capa de «cuenta de cliente» por encima de las empresas, propongo calcularlo a nivel de instalación y dejarlo escrito en un ADR. Si más adelante hubiera cuentas de cliente, se calcularía por cuenta |

También hay que añadir:

- **Declaración responsable** (Orden art. 15): incluye nombre, NIF y dirección postal del productor. Está fuera de alcance (`propuesta.md`), pero conviene saber que lleva los mismos datos.
- `RegistroAlta/IDVersion`: `1.0` (lista L15).

### A.4 Implicaciones para el diseño

1. **El bloqueo que manda es el de la cadena, no el de la serie.**
   - Como todas las series de una empresa comparten cadena, dos emisiones de la misma empresa en series distintas también se serializan.
   - Propuesta: una fila «cabeza de cadena» por *(empresa, instalación)* con el último registro (NIF, número y serie, fecha de expedición, huella y fecha y hora de generación).
   - En la misma transacción: `SELECT … FOR UPDATE` de la cabeza de cadena, luego el contador de la serie, la factura, el registro y la fila del *outbox*. Siempre en ese orden, para evitar interbloqueos.
   - Con la cabeza bloqueada, el contador por serie ya no compite: queda absorbido por ese bloqueo, aunque se sigue necesitando para numerar.
   - Empresas distintas van en paralelo.
   - **Tests:** el de muchos hilos en la misma serie, más uno de dos series de la misma empresa (deben serializarse sin huecos ni cadenas bifurcadas) y otro de dos empresas (deben ir en paralelo).
2. **Fecha y hora de generación monótonas por cadena.** Se lee la hora dentro del bloqueo. El orden de generación es el orden de expedición (FAQ nº 14). Si la hora actual es más de un minuto anterior a la del último registro (art. 7.i.2.º), en modo VERI\*FACTU la orden no obliga a nada (art. 3). Recomiendo alarma visible y evento de auditoría, sin bloquear la facturación (criterio de la FAQ nº 14 y del art. 7.j/6.f para NO VERI\*FACTU), y decidirlo en un ADR.
3. ***Outbox* por empresa.** La cabecera admite un único `ObligadoEmision`, así que cada lote es de una sola empresa, hasta 1.000 registros (Orden, anexo §2.2). Los registros se envían en el orden de la cadena. **No verificado:** si el `TiempoEsperaEnvio` se aplica por obligado o por certificado remitente. Hay que mirarlo en la descripción del servicio y en las pruebas (puntos 1 y 2 del M0).
4. **Representación.** Con un solo certificado, enviar registros de varias empresas exige actuar como colaborador social o apoderado (Orden art. 5. FAQ nº 15). **No sé si el entorno de pruebas lo comprueba.** Hay que añadirlo al punto 1 del M0: probar a enviar con un `ObligadoEmision` distinto del titular del certificado. Si lo rechaza, la demo multiempresa con la AEAT real se limita a una empresa (la del titular) y el resto va al simulador.
5. **Interfaz (Orden art. 2.d; FAQ nº 6):** la empresa activa siempre visible (razón social y NIF) y un aviso consultable de que la instalación lleva varias empresas. Es fácil y conviene ponerlo como requisito en la v1.
6. **Aislamiento.** El art. 2.a de la orden y el art. 7.a del RRSIF coinciden con el reto 4 de `propuesta.md` (RLS o filtro por empresa). Los registros, el libro y la exportación van siempre por empresa.
7. **Instalación y *resets* de la demo.** Si la base de la demo se reinicia:
   - cada empresa debe recibir un `NumeroInstalacion` nuevo, por la regla de «pasado, presente o futuro»;
   - en el entorno de pruebas de la AEAT, repetir número y serie provoca «Registro de facturación duplicado» (FAQ nº 5). Recomiendo que el código de serie de la demo lleve el año y un sufijo por instalación, o no reiniciar nunca la base que habla con la AEAT y reiniciar solo la del simulador.
8. **Anulaciones y rectificativas en la misma cadena** (Orden art. 7.d): una anulación es un registro más de la cadena de la empresa y una rectificativa es un alta.
9. **Cambio de NIF de una empresa** (fusión): la cadena sigue y `RegistroAnterior/IDEmisorFactura` puede ser distinto. **Fuera de alcance** en la v1: el NIF de la empresa no se puede cambiar.

### A.5 Privacidad: el NIF del productor va en cada registro

- Si el productor del software es una persona física, su **nombre y su NIF van en el bloque `SistemaInformatico` de cada registro** de cada empresa (Orden, anexo §2.6). Son datos personales, y además la AEAT valida los NIF contra su censo, así que no vale uno inventado en el entorno real.
- Lo mismo pasa con el NIF y el nombre del emisor si en el punto 1 del M0 se envía con el NIF propio como emisor: aparecen en `IDFactura/IDEmisorFactura`, en `NombreRazonEmisor`, en la cabecera y en la **URL del QR**.
- Recomendaciones para el repositorio público:
  - Productor y emisor por **variables de entorno o secretos**, sin valor por defecto en el código, en `application.yml`, en el `docker-compose.yml` ni en el CI. El certificado, igual (y en `.gitignore`).
  - **Tests, fixtures, simulador y demo pública con datos ficticios.** Usar los NIF de ejemplo de los documentos de la AEAT (por ejemplo, los del documento de la huella) en vez de NIF reales de nadie.
  - Cualquier XML o respuesta capturada del entorno de pruebas real se **anonimiza antes de subirla** (NIF, nombres, CSV de respuesta). Mejor un test que lo compruebe con un *grep* en el CI.
  - Los logs y los artefactos del CI no deben imprimir el XML completo con datos reales.
  - Si la demo pública habla con el simulador, enseña datos ficticios. Si hablara con la AEAT real, cada PDF y cada QR llevarían esos datos.

---

## B. Subconjunto fiscal de la primera versión (punto 5)

### B.1 Tipos de factura y de rectificativa en el registro

**Orden, anexo §6, lista L2** (verificado):

| Clave | Descripción literal |
|---|---|
| F1 | Factura (art. 6, 7.2 y 7.3 del RD 1619/2012) |
| F2 | Factura Simplificada y Facturas sin identificación del destinatario art. 6.1.d) RD 1619/2012 |
| F3 | Factura emitida en sustitución de facturas simplificadas facturadas y declaradas |
| R1 | Factura Rectificativa (Error fundado en derecho y art. 80 Uno Dos y Seis LIVA) |
| R2 | Factura Rectificativa (art. 80.3) |
| R3 | Factura Rectificativa (art. 80.4) |
| R4 | Factura Rectificativa (Resto) |
| R5 | Factura Rectificativa en facturas simplificadas |

**Lista L3, `TipoRectificativa`:** `S` = por sustitución; `I` = por diferencias.

Notas:

- El art. 80.3 de la Ley del IVA trata del concurso del destinatario y el 80.4 de los créditos incobrables. El 80.Uno, Dos y Seis, de devoluciones, descuentos posteriores, resolución de operaciones y bases provisionales. Esto último lo digo de memoria: **no lo he releído hoy**.
- La FAQ nº 16 remite a las preguntas frecuentes del SII para el detalle de la rectificación. **No las he leído.**

**Validaciones v1.2.2** (verificado, apartados del registro de alta):

- `TipoRectificativa` es obligatorio si `TipoFactura` es R1–R5, y solo se admite en ese caso.
- `FacturasRectificadas`: solo con R1–R5 (no obligatoria para la AEAT, pero el art. 15.4 del RD 1619/2012 exige identificar la factura rectificada salvo los *rappels*). `FacturasSustituidas`: solo con F3.
- `ImporteRectificacion` (`BaseRectificada`, `CuotaRectificada`) es **obligatorio si y solo si `TipoRectificativa = S`**.
- `Destinatarios`: obligatorio con F1, F3 y R1–R4. **Prohibido con F2 y R5.**
- F2: Σ(`BaseImponibleOimporteNoSujeto` + `CuotaRepercutida`) ≤ 3.000,00 € (con 10 € de margen).
- `CuotaRepercutida` = base × tipo / 100 ± 10 € y con el mismo signo que la base. No se comprueba si `TipoRectificativa = I`.
- `Macrodato` es obligatorio si |`ImporteTotal`| ≥ 100.000.000 €.

### B.2 Cómo se rectifica, se anula y se subsana: FAQ nº 16 (v1.4) [nº 17 v1.3]

Verificado. Resumen:

- **Antes de expedir:** se corrige sin más. Los borradores no generan registro (FAQ nº 10).
- **2.a) Error previsto en el Reglamento de facturación** (RD 1619/2012): **factura rectificativa** nueva, con su código R. «Con carácter general, todas las facturas emitidas, en la medida en que respondan a operaciones realmente efectuadas […] no pueden anularse.» La rectificación puede ser «por medio de la sustitución de la factura inicial por una nueva factura o bien por la modificación de la factura inicial». Los registros que se generan «serán siempre "RF de alta"». El registro original erróneo se queda como está, aunque fuera aceptado o aceptado con errores, y «se dan por solucionadas […] cuando se reciba/n correctamente RF de la/s nueva/s factura/s rectificativa/s».
- **2.b) Error que no está en el Reglamento de facturación pero afecta a campos «internos» del registro** (codificaciones): se corrige la factura y se genera un **registro de alta de subsanación** (`Subsanacion = S`). Si el registro original fue **rechazado**, la subsanación lleva `Subsanacion = S` y `RechazoPrevio = X`. Lista L17 (verificada): N = sin rechazo previo; S = hubo rechazo previo; X = el registro no existe en la AEAT. No se admiten `Subsanacion = N` con `RechazoPrevio = S` o `X`. «MUY POCO FRECUENTES.»
- **2.c) Error que no está en el Reglamento ni en el registro:** se corrige la factura sin registro nuevo.
- **2.d) «Toda la factura» está mal o no debió emitirse** (y el Reglamento de facturación no obliga a rectificar): **registro de anulación** (RRSIF art. 11.1: «cuando se haya emitido erróneamente una factura»). Ejemplos: una operación que no existió, facturas de prueba o de formación. La factura anulada no tiene efecto fiscal, pero los dos registros se conservan o se remiten. Ayuda a justificarlo que la factura no se haya entregado al cliente. Tras anular se puede expedir una factura nueva y correcta (no rectificativa).
- No hay plazo máximo para subsanar o anular: «en cuanto sea posible». La subsanación o la anulación pueden hacerse desde otro SIF.

**FAQ nº 5 (v1.4) [nº 6 v1.3]:** tras anular **no se puede reutilizar el número**. Un alta con un `IDFactura` (emisor, número y serie, fecha) que ya existe en la AEAT se rechaza como duplicada.

**RD 1619/2012, art. 15** (verificado; última modificación del 15.4 por el RD 1075/2017):

- Rectificativa obligatoria si no se cumplen los arts. 6 o 7, si la cuota se determinó mal o si se dan los supuestos del art. 80 de la Ley del IVA (15.1 y 15.2).
- Plazo de 4 años (15.3).
- Una factura nueva que identifica a la rectificada. Puede rectificar varias si las identifica. Los descuentos por volumen (*rappels*) pueden ir por periodo (15.4; FAQ nº 18).
- Los importes se pueden consignar «bien indicando directamente el importe de la rectificación, con independencia de su signo, bien tal y como queden tras la rectificación efectuada, señalando igualmente en este caso el importe de dicha rectificación» (15.5). Lo primero corresponde a *por diferencias* y lo segundo a *por sustitución*.
- 15.6: las facturas que sustituyen o canjean simplificadas **no son rectificativas** (F3).
- Series específicas obligatorias para las rectificativas (arts. 6.1.a.2.º y 7.1.a.4.º).

**FAQ nº 26 (v1.4) [nº 27 v1.3], F3** (verificado):

- Corregir una F3 exige dos F3 nuevas: una negativa y otra correcta.
- Si el error está en la F2, primero se emite una R5 y luego una F3 de la R5.
- Las F3 no cuentan para el modelo 303 y deben llevar destinatario y `FacturasSustituidas`.
- Es complejidad que la v1 no necesita.

### B.3 «Importe total» y retención de IRPF: FAQ nº 19 (v1.4) [nº 20 v1.3]

Verificado:

- «El Importe Total Factura se calcula por el total de Base Imponible (deducidos los descuentos en factura) más cuota repercutida del Impuesto indirecto (normalmente IVA).» Fórmula de las validaciones: `ImporteTotal = Σ(BaseImponibleOimporteNoSujeto + CuotaRepercutida + CuotaRecargoEquivalencia)` de todas las líneas del desglose. Si no cuadra, es un aviso, no un rechazo (±10 €). `CuotaTotal = Σ(CuotaRepercutida + CuotaRecargoEquivalencia)`.
- La retención, los suplidos, el recargo financiero y la retención por garantía «no afectan a la base ni a la cuota de IVA, ni al "Importe Total"»: alteran el «total a pagar». «En conclusión la retención a cuenta del IRPF o IS que vaya en factura, **no se incluirá en el registro de facturación**.»
- Recomendación de la FAQ: imprimir **«Total factura»** (el que va en el QR) y **«Total a pagar»** por separado, con las retenciones y suplidos entre medias.
- Implicación para `huella`:
  - la retención es un dato de la factura y del PDF, pero **no del XML, de la huella ni del QR**;
  - en el libro de facturas emitidas puede ir como columna informativa;
  - el modelo calcula `importeTotal` (IVA incluido, sin retención) y `totalAPagar` (`importeTotal − retención`).
- Redondeo (reto 5 de `propuesta.md`): la AEAT compara la cuota de cada línea del desglose con base × tipo / 100 con ±10 € de margen. El desglose agrupa por tipo (hasta 12 `DetalleDesglose` por registro, según el anexo de la orden). Recomiendo calcular la cuota **por tipo sobre la suma de bases** y redondear a 2 decimales con `HALF_UP` una sola vez por grupo, para que el PDF, el XML y la huella coincidan. Así el margen de la AEAT no hace falta. Ojo: «IVA de varios tipos por línea» de `propuesta.md` en el registro se convierte en «un desglose por tipo», no por línea.

### B.4 Facturas de prueba: FAQ nº 10 (v1.4) [nº 11 v1.3]

Verificado:

- Los borradores, proformas y albaranes son legítimos, pero sus registros deben conservarse inalterables (art. 29.2.j de la LGT, en vigor desde octubre de 2021).
- «No está aceptado en la normativa que un SIF operativo que factura "en real", ya sea VERI\*FACTU (en cuyo caso apuntaría al entorno de producción) o NO VERI\*FACTU, pueda producir “facturas ficticias”». Las facturas de prueba de un SIF en producción son reales y deben anularse inmediatamente (registro de anulación remitido).
- Se recomienda una función de «facturar en pruebas o formación» que use «una serie especial de tipo PRU 25 XXXX», las rotule «de pruebas» y garantice su anulación al terminar.

Para `huella`:

- Todo va al **entorno de pruebas** (`prewww2.aeat.es`) o al simulador, nunca a producción (la configuración solo admite esa URL, como dice `propuesta.md`). Por eso las facturas del proyecto no son facturas reales y no aplica la obligación de anular.
- Aun así, para que sea creíble:
  - una **serie de pruebas** por empresa, con prefijo `PRU` y año;
  - una acción «terminar pruebas» que anule en bloque las facturas de esa serie (enseña el flujo de anulación de la FAQ);
  - el PDF con marca de agua «Entorno de pruebas — sin validez fiscal»;
  - el QR apuntando a la URL de cotejo de pruebas (`https://prewww2.aeat.es/wlpl/TIKE-CONT/ValidarQR`, según `fuentes.md`).
- Ojo con la leyenda «Factura verificable en la sede electrónica de la AEAT» en un PDF de pruebas: es la leyenda reglamentaria (RD 1619/2012 art. 6.5.b), pero aquí solo es verificable en el entorno de pruebas. La marca de agua evita confusiones.

### B.5 Tipos de IVA en la península y Baleares a 14-12-2026

**Verificado en el BOE** (Ley 37/1992, texto consolidado, [BOE-A-1992-28740](https://www.boe.es/buscar/act.php?id=BOE-A-1992-28740), «Última actualización, publicada el 25/11/2026»):

| Tipo | Valor | Fuente |
|---|---|---|
| General | **21 %** | Art. 90.Uno. Sin cambios desde el RD-ley 20/2012 |
| Reducido | **10 %** | Art. 91.Uno |
| Superreducido | **4 %** | Art. 91.Dos. Desde el 1-1-2025 incluye los aceites de oliva (91.Dos.1.1.º.g; RD-ley 4/2024) |
| Cero | **0 %** | Art. 91.Cuatro. Solo entregas en concepto de donativo a entidades sin fines lucrativos |

El art. 91 cambió con efectos del 1-12-2026 por el RD-ley 29/2026, de 6 de octubre (BOE-A-2026-20823), que sustituye al RD-ley 26/2026, derogado por el Congreso. Los cambios afectan a la vivienda:

- arrendamientos de viviendas amuebladas de hasta 30 noches: pasan de exentos al 10 %;
- obras de renovación en viviendas destinadas al alquiler como vivienda habitual: 10 %;
- viviendas protegidas de calificación permanente: 4 %.

No cambian los tipos generales. **Verificado** en las notas del texto consolidado y en la tabla de la AEAT de abajo.

**Tipos temporales en 2026** (respuesta a la crisis de Oriente Medio):

- **Verificado en la AEAT** ([Manual práctico IVA 2026, «Tipos impositivos»](https://sede.agenciatributaria.gob.es/Sede/ayuda/manuales-videos-folletos/manuales-practicos/manual-iva-2026/capitulo-01-novedades-destacar-2026/tipos-impositivos.html), página actualizada el 30-09-2026): 10 % para la electricidad (potencia de hasta 10 kW o bono social con vulnerabilidad severa), el gas natural, las briquetas, los *pellets* y la leña del 22-03-2026 al 31-05-2026. Para el GLP, el queroseno y los carburantes, hasta el 30-06-2026. Después, otra vez 21 %.
- **Verificado en la AEAT** ([noticia del 30-09-2026](https://sede.agenciatributaria.gob.es/Sede/todas-noticias/2026/septiembre/30/nuevas-medidas-marco-plan-integral-medio.html), actualizada el 05-11-2026) y en el BOE ([BOE-A-2026-25362](https://www.boe.es/buscar/doc.php?id=BOE-A-2026-25362), decreto foral de Navarra de armonización, que reproduce la medida estatal): el **RD-ley 25/2026, de 29 de septiembre**, prevé el 10 % para la electricidad, el gas, los *pellets* y la leña en **noviembre y diciembre de 2026**, condicionado al IPC. Para diciembre, solo si el IPC de octubre de 2026 de la subclase de electricidad (o de gas) supera en más de un 15 % el de octubre de 2025, según el INE.
- **Verificado en la AEAT** ([Tipos impositivos en el IVA 2026, PDF](https://sede.agenciatributaria.gob.es/static_files/Sede/Tema/IVA/IVA_reperc/Tipos_IVA_2026.pdf), pie «8 de octubre de 2026», `Last-Modified 25-11-2026`): nota (1), «Desde el 22.03.2026 hasta el 31.05.2026 se aplica el 10%. **El resto del periodo 2026 se aplica el tipo general del 21%.**»
- **No verificado:** el dato del INE del IPC de electricidad y gas de octubre de 2026. **Según la búsqueda** (una guía comercial, [Roams](https://roams.es/actualidad/energia/iva-luz-gas-seguira-21-diciembre-suben-11-1-5-3-anual-menos-15/)), la electricidad subió un 11,1 % y el gas un 5,3 %, por debajo del 15 %, así que en diciembre se queda en el 21 %. Encaja con la tabla de la AEAT.
- **Conclusión:** a 14-12-2026 los tipos son 21, 10 y 4 %. Lo temporal de 2026 solo afecta a la energía, terminó en mayo y junio, y la prórroga de noviembre y diciembre era condicional: según la AEAT, en el resto de 2026 se aplica el 21 %. Para la v1 da igual, porque el suministro de energía queda fuera de alcance.

**Por qué el catálogo de tipos debe tener fechas de vigencia:** las validaciones v1.2.2 (§15.1, verificado) admiten como `TipoImpositivo` 0, 2, 4, 5, 7,5, 10 y 21, pero el 5 solo entre el 1-7-2022 y el 30-9-2024, y el 2 y el 7,5 solo entre el 1-10-2024 y el 31-12-2024. Recomiendo una tabla `tipo_iva(valor, vigente_desde, vigente_hasta)` y una validación de que el tipo esté vigente en la fecha de la operación. El tipo aplicable es el del devengo (Ley del IVA, art. 90.Dos).

### B.6 Retención de IRPF en facturas de profesionales

**Verificado en el BOE:** Reglamento del IRPF, RD 439/2007 ([BOE-A-2007-6820](https://www.boe.es/buscar/act.php?id=BOE-A-2007-6820), texto consolidado actualizado el 25-11-2026; el art. 95.1 se modificó por última vez con el RD 31/2023), **art. 95.1**:

- **15 %** general sobre los ingresos íntegros de actividades profesionales.
- **7 %** para quien inicia una actividad profesional: «en el período impositivo de inicio de actividades y en los dos siguientes, siempre y cuando no hubieran ejercido actividad profesional alguna en el año anterior». Debe comunicarlo por escrito al pagador.
- 7 % también para recaudadores municipales, mediadores de seguros con auxiliares externos, delegados comerciales de Loterías y ciertos artistas (grupos y agrupaciones del IAE citados).
- Los porcentajes se reducen un 60 % con la deducción por rentas de Ceuta y Melilla (art. 68.4 de la ley).
- **Art. 76** (verificado): están obligados a retener las personas jurídicas y entidades, y los empresarios y profesionales cuando pagan rentas en el ejercicio de su actividad. Por tanto, la retención solo aparece si **el cliente es una empresa o un profesional**. Un consumidor final no retiene, y por eso una F2 no lleva retención.
- El RD-ley 43/2026 (verificado: no toca las retenciones) solo cambia los pagos fraccionados y crea un régimen anual de IVA para pequeños empresarios desde 2027 (REDA).

Para `huella`:

- un porcentaje de retención por factura: 0, 7 o 15, con el 15 propuesto si el emisor es una persona física profesional y el cliente es una empresa;
- calculado sobre la base imponible total (ingresos íntegros, sin IVA);
- solo en F1 y en sus rectificativas, y fuera del registro de facturación (B.3).

Otros tipos (19 % en alquileres, rendimientos agrícolas del 1 o el 2 %, módulos del 1 %) quedan fuera.

### B.7 Datos obligatorios de las facturas (RD 1619/2012)

**Verificado en el BOE** ([BOE-A-2012-14696](https://www.boe.es/buscar/act.php?id=BOE-A-2012-14696), texto consolidado actualizado el 31-03-2026). La última modificación de los arts. 6 y 7 es la del RD 1007/2023, que añadió el apartado 5. El RD 238/2026 modificó el art. 8.1 (medios de expedición), no los arts. 6 y 7.

**Factura completa (art. 6.1):**

- a) Número y, en su caso, serie, con numeración correlativa dentro de cada serie. Se permiten series separadas por establecimientos o por tipo de operaciones. Son obligatorias series específicas para, entre otras, las rectificativas y las expedidas por el destinatario o por terceros.
- b) Fecha de expedición.
- c) Nombre y apellidos o razón social **del emisor y del destinatario**.
- d) NIF del emisor. El del destinatario es obligatorio en entregas intracomunitarias exentas, en inversión del sujeto pasivo y en operaciones en el territorio del IVA con emisor establecido. En la práctica, casi siempre.
- e) **Domicilio** del emisor y del destinatario.
- f) Descripción de las operaciones, con los datos necesarios para la base imponible, **el precio unitario sin impuesto** y los descuentos no incluidos en él.
- g) Tipo o tipos impositivos.
- h) Cuota repercutida, consignada por separado.
- i) Fecha de la operación o del pago anticipado, si es distinta de la de expedición.
- j) Si está exenta, la referencia al precepto o la indicación de que está exenta.
- k) Medios de transporte nuevos.
- l) «Facturación por el destinatario».
- m) «Inversión del sujeto pasivo».
- n) «Régimen especial de las agencias de viajes».
- o) Mención del régimen de bienes usados, objetos de arte o antigüedades.
- p) «Régimen especial del criterio de caja».
- **6.2:** la base se separa por cada tipo impositivo distinto y por las partes exentas o con inversión del sujeto pasivo.
- **6.5:** si se expide con un SIF del RRSIF, el **código QR** y, solo si se remiten todos los registros, la frase «Factura verificable en la sede electrónica de la AEAT» o «VERI\*FACTU».

**Factura simplificada (art. 7.1):**

- a) Número y serie correlativos. Series separadas posibles por establecimientos, por tipo de operación, por las expedidas por terceros y por las rectificativas. Además: «Cuando el empresario o profesional expida facturas conforme a este artículo y al artículo 6 para la documentación de las operaciones efectuadas en un mismo año natural, **será obligatoria la expedición mediante series separadas** de unas y otras.»
- b) Fecha de expedición.
- c) Fecha de la operación, si es distinta.
- d) NIF y nombre o razón social **del emisor**.
- e) Identificación del tipo de bienes o servicios.
- f) Tipo impositivo y, opcionalmente, «IVA incluido». Si hay varios tipos, la base de cada uno por separado.
- g) **Contraprestación total.**
- h) En las rectificativas, referencia a la factura rectificada y a lo que se modifica.
- i) Las menciones de las letras j) a p) del art. 6.1.
- **7.2:** si el destinatario es empresario o profesional y lo pide, también su NIF y domicilio y la cuota por separado. En el registro, ese caso va como F1 con `FacturaSimplificadaArt7273 = S`.
- **7.5:** el QR y la frase, como en el 6.5.

**Límites de la simplificada (art. 4):**

- **400 €, IVA incluido**, en general, o cuando deba expedirse una rectificativa (4.1).
- **3.000 €, IVA incluido**, en ventas al por menor, ambulancia, a domicilio, transporte de personas, hostelería y restauración, discotecas, cabinas telefónicas, peluquería y belleza, instalaciones deportivas, fotografía, aparcamiento, alquiler de películas, tintorería y autopistas de peaje (4.2.a–n).
- Prohibida en entregas intracomunitarias exentas, ventas a distancia y algunas operaciones con inversión del sujeto pasivo (4.4).
- La AEAT valida F2 ≤ 3.000 € (B.1).

### B.8 Tabla de alcance de la v1

Coherente con «Fuera de alcance» de `propuesta.md`: solo IVA en régimen general, sin IGIC ni IPSI, sin regímenes especiales, sin operaciones intracomunitarias ni exportaciones.

| Elemento | v1 | Motivo y cita |
|---|---|---|
| **F1** factura completa | **Entra** | Núcleo. RD 1619/2012 art. 6. Destinatario obligatorio (validaciones B.1) |
| **F2** simplificada | **Entra.** Sin destinatario, serie propia, máximo 400 € con IVA. Hasta 3.000 € si la empresa declara una actividad del art. 4.2. Bloqueo duro por encima de 3.000 € | RD 1619/2012 arts. 4 y 7. Validación F2 ≤ 3.000 € |
| F2 con datos del destinatario (art. 7.2, `FacturaSimplificadaArt7273`) y F2 sin destinatario del art. 6.1.d | Fuera | Casos frontera. Si el cliente pide sus datos, se emite una F1 |
| F3, sustitución o canje de simplificadas | Fuera (después) | FAQ nº 26: correcciones con F3 negativas, `FacturasSustituidas`, cobros dobles |
| **R1** (error fundado en derecho y art. 80 Uno, Dos y Seis: devoluciones, descuentos posteriores, resolución de la operación, tipo o cuota mal aplicados) | **Entra** | Lista L2. RD 1619/2012 art. 15.2. Asignar R1 o R4 según la causa es una interpretación mía: hay que confirmarla con las FAQ del SII |
| **R4** (resto: otros datos erróneos de la factura) | **Entra** | Lista L2. RD 1619/2012 art. 15.1 |
| R2 (concurso, art. 80.3) y R3 (créditos incobrables, art. 80.4) | Fuera | Procedimientos propios (concurso, reclamación del impago) |
| **R5**, rectificativa de una simplificada | **Entra** | Lista L2. Sin destinatario. En serie de rectificativas |
| **Rectificación por diferencias** (`TipoRectificativa = I`) | **Entra** (la única en la v1) | RD 1619/2012 art. 15.5. Las sumas del libro son aditivas. Los errores de datos se resuelven con un abono total más una factura nueva (la FAQ nº 26 admite la sustitución «mediante una o dos facturas») |
| Rectificación por sustitución (`S`, con `ImporteRectificacion`) | Fuera en la v1 (candidata a v1.1) | Obliga a restar los importes rectificados en el libro y en los totales, y añade un bloque y validaciones |
| Una rectificativa para varias facturas; *rappels* por periodo | Fuera | RD 1619/2012 art. 15.4. FAQ nº 18. En la v1, una rectificativa rectifica una factura |
| **Anulación** (registro de anulación) | **Entra**, con un aviso en la interfaz: solo si la factura se expidió por error o es de prueba; si la operación existió, se rectifica | RRSIF art. 11.1. FAQ nº 16 (2.d) y nº 10 |
| **Subsanación** (`Subsanacion = S`, `RechazoPrevio` N, S o X) | **Entra**: es necesaria para tratar los rechazos y los aceptados con errores | FAQ nº 16 (2.b). Lista L17 |
| Numeración que no se reutiliza tras anular | **Entra** (regla) | FAQ nº 5 |
| `Impuesto` | Solo `01` (IVA) | IGIC, IPSI y «otros» fuera (`propuesta.md`). FAQ nº 22 y nº 25 |
| `ClaveRegimen` | Solo `01` (régimen general) | El resto de la lista L8A, fuera: 02 exportación, 03 REBU, 04 oro, 05 y 09 agencias de viajes, 06 grupos, 07 criterio de caja, 08 IPSI o IGIC, 10 cobros por cuenta de terceros, 11 arrendamiento de local, 14 y 15 IVA pendiente de devengo, 17 OSS e IOSS, 18 recargo de equivalencia, 19 REAGYP, 20 simplificado |
| `CalificacionOperacion` | Solo `S1` (sujeta y no exenta, sin inversión) | S2 (inversión del sujeto pasivo), N1 y N2 (no sujetas), fuera |
| Exentas (`OperacionExenta` E1–E6) | Fuera. E1 (art. 20: sanidad, enseñanza, seguros…) sería la primera ampliación | Exige la mención del art. 6.1.j y un desglose sin tipo ni cuota |
| Tipos de IVA | **21, 10 y 4 %**, en un catálogo con fechas de vigencia | Ley del IVA arts. 90 y 91. Validaciones §15.1 |
| 0 % (donativos, art. 91.Cuatro) y tipos temporales de energía | Fuera, aunque el catálogo con vigencias los admitiría | B.5 |
| Recargo de equivalencia | Fuera | `propuesta.md`. Clave 18 |
| Varios tipos de IVA en una factura | **Entra**: líneas con tipos distintos y un desglose por tipo (máximo 3 de los 12 `DetalleDesglose` posibles) | RD 1619/2012 art. 6.2. Orden, anexo, bloque 3 |
| Descuento por línea | **Entra**: se resta de la base y el precio unitario se imprime sin impuesto | RD 1619/2012 art. 6.1.f. FAQ nº 19 («deducidos los descuentos») |
| `FechaOperacion` | **Entra** (opcional, si es distinta de la de expedición) | RD 1619/2012 art. 6.1.i. RRSIF art. 10.1.e |
| **Retención de IRPF** | **Entra**: 0, 7 o 15 % por factura sobre la base, solo en F1 y sus rectificativas. Se muestran «Total factura» y «Total a pagar». Fuera del XML, de la huella y del QR | Reglamento del IRPF arts. 95.1 y 76. FAQ nº 19 |
| Otras retenciones (19 % en alquileres, 1 o 2 % agrícolas, módulos), suplidos, recargo financiero | Fuera | FAQ nº 19 (no forman parte del importe total) |
| Destinatario | **Un solo destinatario con NIF español** | `IDOtro` (extranjeros, NIF-IVA, pasaporte) y varios destinatarios, fuera. Las operaciones intracomunitarias ya estaban fuera |
| Facturas expedidas por el destinatario o por terceros (`EmitidaPorTerceroODestinatario`) | Fuera | RD 1619/2012 art. 5. FAQ nº 9 |
| `Cupon`, `Macrodato` | Fuera. Se limita el importe de una factura muy por debajo de 100 M€ para que `Macrodato` no haga falta | Validaciones B.1 |
| Moneda | Solo euros | RRSIF art. 10.2 |
| Series | **Entra**: tipo de serie (ordinaria, simplificada, rectificativa o de pruebas), con validación de que el tipo de factura casa con su serie | RD 1619/2012 arts. 6.1.a y 7.1.a |
| Facturas de prueba | **Entra** como serie `PRU` con anulación en bloque (opcional en la v1) y marca de agua | FAQ nº 10 |

**Subconjunto mínimo pero creíble recomendado:**

- F1, F2, R1, R4 y R5 por diferencias, más anulación y subsanación;
- IVA (`01`) en régimen general (`01`), sujeto y no exento (`S1`), al 21, 10 o 4 % con varios tipos por factura;
- retención de IRPF del 15 o el 7 %;
- euros y un destinatario nacional;
- series tipadas.

Cubre la factura de un autónomo o de una pyme de servicios en la península, cualquier corrección (abono parcial o total más factura nueva) y los tres flujos de registro (alta, anulación, subsanación) sin entrar en regímenes especiales. Siguientes ampliaciones naturales: rectificación por sustitución, exentas E1, F3.

---

## C. Lo que no he podido comprobar

1. Si en **diciembre de 2026** se aplica el 10 % de IVA a la electricidad y el gas del RD-ley 25/2026. Depende del IPC de octubre del INE, que no he consultado. La AEAT dice 21 % para el resto de 2026 y, según la búsqueda, no se cumplió el umbral. No afecta a la v1.
2. La **convalidación** del RD-ley 43/2026 (plazo de 2028) y del RD-ley 25/2026. La ficha del BOE del 43/2026 no muestra referencias posteriores.
3. El **RD 238/2026** en sí. La fecha del 06-10-2028 sale de la FAQ v1.4 y de la página de novedades de la AEAT, las dos verificadas.
4. Si el `TiempoEsperaEnvio` cuenta por obligado o por remitente, y si el **entorno de pruebas** exige representación para enviar con un `ObligadoEmision` que no es el titular del certificado (puntos 1 y 2 del M0).
5. El diseño de registro (Excel, con la pestaña «A) Cuadro Operativa Alta» que cita la FAQ nº 16 para la subsanación) y los XSD: nombres exactos de los elementos y cardinalidades. Siguen pendientes del punto 2 del M0.
6. Las preguntas frecuentes del SII sobre rectificativas (cuándo R1 y cuándo R4), a las que remite la FAQ nº 16.
7. La Ley del IRPF (art. 101.5). Solo he leído el reglamento (arts. 76 y 95).
8. El texto del art. 80 de la Ley del IVA: lo describo de memoria en B.1.

## D. Cambios que sugiero en los documentos de `huella` (no he tocado nada)

- **`fuentes.md`:**
  - FAQ → **v1.4, 14-12-2026**, con la URL de `sede.agenciatributaria.gob.es` (la de `www.agenciatributaria.es` todavía sirve la v1.3) y una nota de la renumeración.
  - Añadir el RD-ley 43/2026 (BOE-A-2026-24701), verificado; las validaciones v1.2.2 (08-04-2026); el Reglamento del IRPF; la Ley del IVA consolidada; y la tabla de tipos de la AEAT de 2026.
  - Cambiar «nº 15» por «nº 14» (art. 7.i) y «nº 14» por «nº 13» (responsabilidad del fabricante).
- **`propuesta.md`:**
  - El calendario: ahora todos antes del 06-10-2028 (RD-ley 43/2026), pendiente de convalidación. La fila de riesgo «El aplazamiento a 2028…» ya no es una hipótesis.
  - El art. 7.i y el verificador de la cadena (6.e) son **voluntarios** en VERI\*FACTU (Orden art. 3): conviene decirlo así.
  - El reto 2 («dentro de una misma empresa los registros se generan de uno en uno»): añadir que el bloqueo es por cadena (empresa), no por serie.
  - «IVA de varios tipos por línea»: en el registro, el desglose es por tipo.
- **`m0-validacion.md`:** las FAQ citadas (nº 4, 5, 11, 17 y 20) son ahora nº 3, 4, 10, 16 y 19. En el punto 1, añadir la prueba de enviar con otro `ObligadoEmision`.
- **ADR nuevos:** «Cadena por empresa y número de instalación» (A.2–A.4), con el cálculo de `IndicadorMultiplesOT` y la gestión de *resets*, y «Datos del productor fuera del repositorio» (A.5).
