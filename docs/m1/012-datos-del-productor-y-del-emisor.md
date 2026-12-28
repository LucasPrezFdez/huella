# M1 · Fuentes y dudas abiertas del ADR-012

> Anexo del M1, escrito el 14-12-2026 al redactar como propuesta el [ADR-012](../adr/012-datos-del-productor-y-del-emisor.md) (datos del productor y del emisor). Un NIF de sociedad que cita la AEAT con el carácter de control mal no se copia aquí, a propósito.

Fecha: 14-12-2026. **Verificado**: abrí y leí la fuente. **Leído con WebFetch**: la herramienta de lectura web devolvió la cita; no tengo copia del HTML. **Según la búsqueda**: sale de resultados de búsqueda o de terceros. **Sin verificar**: no pude abrir una fuente primaria.

Método:

- Reutilicé las descargas del M0 de hoy: los textos consolidados del RD 1007/2023 y de la Orden HAC/1177/2024, y los PDF de la AEAT (descripción de los servicios web, QR, validaciones y preguntas frecuentes v1.4).
- Descargué el resto en la carpeta de trabajo (`<trabajo>\dl012\`): el índice de la AEAT, los ejemplos de declaración responsable, el servicio de validación no VERI\*FACTU, la descripción en inglés, la firma, y del BOE la LGT, el RD 1065/2007, la Orden EHA/451/2008 y el RGPD.
- Extraje el texto de los PDF con `pdftotext`. Las páginas que cito son las del PDF.
- Busqué en cada documento todo lo que tiene forma de NIF (DNI, NIE, K, L y M, y sociedades) con una expresión regular, y comprobé el carácter de control con un script propio, fuera del proyecto (`<trabajo>\dl012\scripts\nif.mjs`).
- No he tocado nada en la carpeta `huella`.

---

## 1. Normativa (BOE)

### RD 1007/2023, Reglamento de los sistemas informáticos de facturación (RRSIF)

[BOE-A-2023-24840](https://www.boe.es/buscar/act.php?id=BOE-A-2023-24840), texto consolidado, «última actualización publicada el 25/11/2026». **Verificado.**

- **Art. 3.2** ([#a3](https://www.boe.es/buscar/act.php?id=BOE-A-2023-24840#a3)): «El presente Reglamento también se aplicará a los productores y comercializadores […] en las cuestiones relativas a sus respectivas actividades de producción y comercialización de los sistemas informáticos puestos a disposición de los obligados tributarios mencionados en el apartado 1». Base para decir que huella, que no se pone a disposición de nadie para facturar, no necesita declaración. **La lectura es mía.**
- **Art. 7** ([#a7](https://www.boe.es/buscar/act.php?id=BOE-A-2023-24840#a7)): «cuando los sistemas informáticos traten datos personales, deberán garantizar el cumplimiento de lo dispuesto en el Reglamento (UE) 2016/679».
- **Art. 10.1.o** ([#a1-2](https://www.boe.es/buscar/act.php?id=BOE-A-2023-24840#a1-2)) y **11.2.f** ([#a1-3](https://www.boe.es/buscar/act.php?id=BOE-A-2023-24840#a1-3)): el registro lleva el código del sistema y otros datos «junto con los datos identificativos del productor del citado sistema informático».
- **Art. 13** ([#a1-5](https://www.boe.es/buscar/act.php?id=BOE-A-2023-24840#a1-5)), «Declaración responsable de los sistemas informáticos»:
  - 13.1: «Corresponderá a la persona o entidad productora del sistema informático certificar, mediante una declaración responsable, que el sistema informático cumple con lo dispuesto en el artículo 29.2.j) de la Ley 58/2003 […], así como con lo dispuesto en este Reglamento y en las especificaciones que […] se aprueben mediante orden ministerial».
  - 13.2: «deberá constar por escrito y de modo visible en el propio sistema informático en cada una de sus versiones, así como para el cliente y el comercializador en el momento de la adquisición del producto».
  - 13.3: el productor o el comercializador «deberá guardar y conservar las declaraciones responsables de todas las versiones».
  - 13.4: incluirá los datos del sistema «y saber su tipología, composición y funcionalidades», los «datos identificativos y de localización del productor» y «la fecha y lugar en que la firma».
- **Disposición final tercera, letra f** ([#df-3](https://www.boe.es/buscar/act.php?id=BOE-A-2023-24840#df-3)): la orden detalla «la estructura, formato y características de la información de la declaración responsable».

### Orden HAC/1177/2024, especificaciones técnicas

[BOE-A-2024-22138](https://www.boe.es/buscar/act.php?id=BOE-A-2024-22138), sin modificaciones desde su publicación. **Verificado.**

- **Art. 1.2.b y c** ([#a1](https://www.boe.es/buscar/act.php?id=BOE-A-2024-22138#a1)): definen «componente» y «componente principal».
- **Art. 15** ([#a1-7](https://www.boe.es/buscar/act.php?id=BOE-A-2024-22138#a1-7)), «Contenido de la declaración responsable y ubicación de la misma». Es el único artículo del capítulo IV (lo dice el preámbulo).
  - 15.1: empieza con un título fijo en mayúsculas y lleva, «al menos», doce datos «en el mismo orden».
  - 15.1.b: el código del sistema «no podrá coincidir con el de otro sistema informático distinto que pueda producir dicha persona o entidad».
  - 15.1.e y f: si solo funciona como VERI\*FACTU y si admite varios obligados.
  - 15.1.h: «Nombre y apellidos de la persona o razón social de la entidad productora».
  - 15.1.i: su NIF español o, si no tiene, «otro número de identificación».
  - 15.1.j: «Dirección postal completa de contacto».
  - 15.1.k: el productor «deberá hacer constar que dicho sistema informático, en la versión indicada en ella, cumple con lo dispuesto» en la LGT, el reglamento y la orden.
  - 15.1.l: fecha y lugar de la firma.
  - 15.2: contenido recomendado como anexo (otros contactos, web, cómo cumple cada especificación).
  - 15.3: «deberá encontrarse disponible de manera legible e individualizada dentro del propio sistema informático […] y ser accesible por el usuario de forma rápida, fácil e intuitiva».
  - 15.4: cada componente de otro productor lleva su propia declaración.
- **Anexo §2.6** (bloque `SistemaInformatico`): verificado en el M0 ([anexo 04-05](../m0/04-05-multiempresa-y-fiscal.md), A.3). No lo he vuelto a leer.

### Ley 58/2003, General Tributaria

[BOE-A-2003-23186](https://www.boe.es/buscar/act.php?id=BOE-A-2003-23186), texto consolidado, «última actualización publicada el 25/11/2026». **Verificado.**

- **Art. 29.2.j** ([#a29](https://www.boe.es/buscar/act.php?id=BOE-A-2003-23186#a29)): la obligación «por parte de los productores, comercializadores y usuarios» y la posibilidad de exigir que los sistemas «estén debidamente certificados».
- **Art. 201 bis** ([#a2-2](https://www.boe.es/buscar/act.php?id=BOE-A-2003-23186#a2-2)):
  - 1: es infracción «la fabricación, producción y comercialización de sistemas y programas informáticos o electrónicos que soporten los procesos contables, de facturación o de gestión por parte de las personas o entidades que desarrollen actividades económicas», entre otros casos cuando «f) no se certifiquen, estando obligado a ello por disposición reglamentaria».
  - 4: multa fija de 150.000 € por ejercicio y tipo de sistema; la de la letra f, «1.000 euros por cada sistema o programa comercializado en el que se produzca la falta del certificado».

### RD 1065/2007, Reglamento General de gestión e inspección (RGAT)

[BOE-A-2007-15984](https://www.boe.es/buscar/act.php?id=BOE-A-2007-15984), «última actualización publicada el 07/10/2026». **Verificado.**

- **Art. 19.1** ([#a19](https://www.boe.es/buscar/act.php?id=BOE-A-2007-15984#a19)): el NIF de los españoles es «el número de su documento nacional de identidad seguido del correspondiente código o carácter de verificación».
- **Art. 19.2:** NIF con «la L para los españoles residentes en el extranjero y la K para los españoles que, residiendo en España, sean menores de 14 años; siete caracteres alfanuméricos y un carácter de verificación alfabético».
- **Art. 20.2** ([#a20](https://www.boe.es/buscar/act.php?id=BOE-A-2007-15984#a20)): extranjeros sin NIE, con «la M».
- **Art. 22.1** ([#a22](https://www.boe.es/buscar/act.php?id=BOE-A-2007-15984#a22)): el NIF de las entidades incluye la forma jurídica, «un número aleatorio» y «un carácter de control». **No da el cálculo.**

### Orden EHA/451/2008, NIF de personas jurídicas y entidades

[BOE-A-2008-3580](https://www.boe.es/buscar/act.php?id=BOE-A-2008-3580), «última actualización publicada el 15/01/2016» (Orden HAP/5/2016). **Verificado.**

- **Art. 2** ([#a2](https://www.boe.es/buscar/act.php?id=BOE-A-2008-3580#a2)): nueve caracteres: «a) Una letra», «b) Un número aleatorio de siete dígitos» y «c) Un carácter de control». **No da el cálculo.**
- **Art. 3:** letras A, B, C, D, E, F, G, H, J, P, Q, R, S, U y V. **Art. 4:** N para entidades extranjeras. **Art. 5.2:** W para establecimientos permanentes de no residentes.

### Reglamento (UE) 2016/679 (RGPD)

[DOUE-L-2016-80807](https://www.boe.es/buscar/doc.php?id=DOUE-L-2016-80807). **Verificado.**

- **Art. 4.1:** dato personal es «toda información sobre una persona física identificada o identificable», identificable «en particular mediante un identificador, como por ejemplo un nombre, un número de identificación». Solo protege a personas físicas: el NIF de una sociedad no es un dato personal, pero tampoco se puede atribuir facturas inventadas a una empresa real.

---

## 2. AEAT: documentación técnica de VERI\*FACTU

Índice: [Sistemas Informáticos de Facturación y Sistemas VERI\*FACTU](https://www.agenciatributaria.es/AEAT.desarrolladores/Desarrolladores/_menu_/Documentacion/Sistemas_Informaticos_de_Facturacion_y_Sistemas_VERI_FACTU/Sistemas_Informaticos_de_Facturacion_y_Sistemas_VERI_FACTU.html). **Verificado** hoy: enlaza los siete PDF de abajo, el diseño de registro (Excel), las especificaciones de la firma y los esquemas.

### NIF que aparecen, documento por documento

| Documento | Versión y fecha | NIF y páginas | Contexto |
|---|---|---|---|
| [Especificaciones de la huella](https://www.agenciatributaria.es/static_files/AEAT_Desarrolladores/EEDD/IVA/VERI-FACTU/Veri-Factu_especificaciones_huella_hash_registros.pdf) | v0.1.2, 27-08-2024 | `89890001K`: pág. 7 (evento) y págs. 10–12 (los tres casos) | Emisor de los ejemplos de huella y NIF del productor en el evento |
| [Especificaciones del código QR](https://www.agenciatributaria.es/static_files/AEAT_Desarrolladores/EEDD/IVA/VERI-FACTU/DetalleEspecificacTecnCodigoQRfactura.pdf) | v0.5.0, 10-12-2025 | `89890001K`: págs. 8, 14, 15 y 17–20 | Parámetro `nif` de las URL de ejemplo |
| [Especificaciones de la firma](https://www.agenciatributaria.es/static_files/AEAT_Desarrolladores/EEDD/IVA/VERI-FACTU/Espec-Tecnicas/EspecTecGenerFirmaElectRfact.pdf) | v0.1.5, 06-03-2025 | `89890001K` y `89890002E`: págs. 11–14 | Emisor «certificado uno telematicas», destinatario «certificado dos telematicas» y productor «CERTIFICADO UNO TELEMATICAS» |
| [Anexos con ejemplos de la firma (zip)](https://www.agenciatributaria.es/static_files/AEAT_Desarrolladores/EEDD/IVA/VERI-FACTU/Espec-Tecnicas/AnexosEjemplosFirmaRegFact.zip) | Dos XML del 03-02-2025 | `89890001K` (8 veces) y `89890002E` (2) | `ejemploRegistro.xml`, que está en el repositorio, y su versión firmada |
| [Descripción de los servicios web](https://www.agenciatributaria.es/static_files/AEAT_Desarrolladores/EEDD/IVA/VERI-FACTU/Veri-Factu_Descripcion_SWeb.pdf) | v1.0.3, 28-07-2025 | Un NIF de sociedad, que no se copia: págs. 95 y 97. `89890002E`: pág. 96 | Anexo IV (consulta): ese NIF de sociedad es el destinatario o la contraparte, con nombres de relleno («yyyyyyyyyyyyy», «EMPRESAYYYY»). `89890002E` es el `NIFPresentador`. Las peticiones de ejemplo usan marcadores: `AAAA`, `BBBB`, `NNNN` y `XXXXXXXXX` |
| [Versión inglesa](https://www.agenciatributaria.es/static_files/AEAT_Desarrolladores/EEDD/IVA/VERI-FACTU/Veri-Factu_Descripcion_SWeb_EN.pdf) | v1.0.3, 28-07-2025 | Los mismos, en las págs. 97–99 | — |
| [Servicio de validación no VERI\*FACTU](https://www.agenciatributaria.es/static_files/AEAT_Desarrolladores/EEDD/IVA/VERI-FACTU/Descripcion_ServicioWeb_ValidacionNoVerifactu.pdf) | v0.2, 17-09-2025 | `89890001K`: págs. 17, 19 y 24. `89890002E`: págs. 18 y 25–27. **`89890001Z`: págs. 22 y 28** | `89890001Z` es el NIF de una respuesta de ejemplo con `CodigoErrorRegistro` 1123 y el texto «El formato del NIF es incorrecto.. NIF:89890001Z.» |
| [Ejemplos de declaraciones responsables](https://www.agenciatributaria.es/static_files/AEAT_Desarrolladores/EEDD/IVA/VERI-FACTU/EjemplosDeclaracionResponsable.pdf) | Sin versión. `Last-Modified` 17-06-2025; el ejemplo está fechado el 17-05-2025 | Ninguno válido. Marcadores: `A999n999Z` (NIF) y `PT999nnn999` (NIF-IVA extranjero) | Productor «EmpresaProductoraEjemplo S. A.». Para una persona productora da un nombre que el propio documento llama «ficticio». Teléfonos con `nnnn` |
| [Validaciones y errores](https://www.agenciatributaria.es/static_files/AEAT_Desarrolladores/EEDD/IVA/VERI-FACTU/Validaciones_Errores_Veri-Factu.pdf) | v1.2.2, 08-04-2026 | Ninguno | — |
| [Preguntas frecuentes de los desarrolladores](https://sede.agenciatributaria.gob.es/static_files/AEAT_Desarrolladores/EEDD/IVA/VERI-FACTU/FAQs-Desarrolladores.pdf) | v1.4, 14-12-2026 | Ninguno | — |
| [Diseño de registro (Excel)](https://www.agenciatributaria.es/static_files/AEAT_Desarrolladores/EEDD/IVA/VERI-FACTU/DsRegistroVeriFactu.xlsx) | v1.0, 28-10-2024 | Ninguno (busqué en `sharedStrings.xml`) | — |

### Carácter de control de cada uno (cálculo mío)

| NIF | Resultado | Cálculo |
|---|---|---|
| `89890001K` | Correcto | 89890001 mod 23 = 21 → K |
| `89890002E` | Correcto | 89890002 mod 23 = 22 → E |
| `89890001Z` | Incorrecto | Le toca la K. La AEAT lo usa a propósito como NIF mal formado |
| El NIF de sociedad de la descripción de los servicios web (no se copia) | Incorrecto con el algoritmo de uso común | Le corresponde otro dígito de control. Como el algoritmo no tiene fuente primaria, es **sin verificar** |

### Lo que confirma cada documento, además de los NIF

- **Descripción de los servicios web v1.0.3, §4.1, pág. 13** (verificado): «Todos los NIFs se tienen que validar contra la "Base de Datos Centralizada de la AEAT"».
- **Validaciones v1.2.2, §3.1.5, pág. 17** (verificado), bloque `SistemaInformatico`:
  - «Si se cumplimenta NIF, no deberá existir la agrupación IDOtro y viceversa, pero es obligatorio que se cumplimente uno de los dos».
  - «Si se identifica a través de la agrupación IDOtro y CodigoPais sea "ES", se validará que el campo IDType sea "03"».
  - «No se admite el tipo de identificación IDType "07" ("No censado")».
  - `IdSistemaInformatico`: «las dos posiciones, cada una de las cuales deberá ser una letra mayúscula, excepto la Ñ, o un dígito numérico».
  - **No dice** que el NIF del productor tenga que estar identificado en el censo. Sí lo dice del obligado (§3.1.1), del emisor, del tercero y de los destinatarios.
- **Validaciones v1.2.2, §3.1.3, pág. 10:** destinatarios con `IDOtro` y país `ES`, solo tipo 03 o 07; con 07, el país «debe ser "ES"».
- **Validaciones v1.2.2, §4.3.1, pág. 21:** son errores admisibles «Los NIF informados en la agrupación Destinatario que sean correctos, pero no figuren censados en la AEAT, indicando el tipo de identificación "07"».
- **`errores.properties`** (copia del repositorio, `Last-Modified` 30-07-2026): 1123 «El formato del NIF es incorrecto», 1131 (con 07, el ID «ha de ser el NIF de una persona física»), 1176 (NIF del bloque `SistemaInformatico` «incorrecto»), 1177, 1193, 1221, 1223, 2001, 4104 y 4116.
- **Preguntas frecuentes v1.4:**
  - **Nº 2, pág. 8:** «la declaración responsable del productor/fabricante solo debe incorporarse a un producto SIF instalado que cumpla con el RD 1007/2023 (es decir, adaptado) y no a otros SIF que no lo cumplan […], ya que esto último (es decir, certificar un SIF como cumplidor del RD 1007/2023, mediante una declaración responsable, cuando no lo es) sería sancionable».
  - **Nº 3, pág. 9:** «Un SIF se identifica universalmente por la "concatenación" de tres campos: Id.OEF (NIF) + Id.SIF (*) + NºInstalación(**)». La unicidad del Id.SIF se consigue con la identificación del fabricante, «NIF o IdOtro de la agrupación/bloque "SistemaInformatico"».
  - **Nº 4, pág. 13:** los SIF de varios componentes «deberán contar todos ellos con la preceptiva Certificación mediante Declaración Responsable».
  - **Nº 8, pág. 19:** una personalización que no altera los requisitos no necesita declaración propia.

---

## 3. AEAT: preguntas frecuentes de la sede sobre la declaración responsable

[Certificación de los sistemas informáticos: declaración responsable](https://sede.agenciatributaria.gob.es/Sede/iva/sistemas-informaticos-facturacion-verifactu/preguntas-frecuentes/certificacion-sistemas-informaticos-declaracion-responsable.html), «Página actualizada: 10/diciembre/2026». **Leído con WebFetch.**

- Es una «"auto-certificación" del propio productor del producto SIF realizada como Declaración Responsable e incorporada al producto». «En cuanto a su previo registro no está previsto en la norma».
- Dónde: que «se ubique en una opción específica dentro de algún menú, como por ejemplo "Ayuda"».
- No hace falta firma electrónica: «no se exige una firma electrónica del Productor».
- No afecta a todo el software: «no abarca a todos los fabricantes de software, ni a todos los programas».
- Desarrollo propio, «sólo para uso propio (no se comercializa)»: «Cada sistema en operación debe disponer de una Certificación emitida mediante declaración responsable de su productor». «Si el software hubiera sido desarrollado por la propia empresa, será esta la que deba certificarlo».
- Código abierto: «La empresa que efectúe la programación del código o integre partes de otro software, ya sea o no de código abierto, debe realizar la declaración responsable, incorporar los datos obligatorios e indicar qué componentes utiliza». «En el caso de que utilice código abierto, se hará responsable del funcionamiento del mismo».
- Modelos: «Será uno de los de modelos que se publicarán en Sede Electrónica». El de la sección 2 es el que hay hoy.

Índice de esas preguntas: [Preguntas frecuentes (FAQ)](https://sede.agenciatributaria.gob.es/Sede/iva/sistemas-informaticos-facturacion-verifactu/preguntas-frecuentes.html), «Actualizadas a 27 de noviembre de 2026». Leído con WebFetch.

---

## 4. AEAT: comprobación de NIF de terceros

[Comprobación de un NIF de terceros a efectos censales](https://sede.agenciatributaria.gob.es/Sede/ayuda/consultas-informaticas/presentacion-declaraciones-ayuda-tecnica/modelo-030/comprobacion-nif-terceros-efectos-censales.html), actualizada el 01-12-2026. **Leído con WebFetch.**

- «Puedes acceder identificándote con Cl@ve Móvil o con certificado o DNI electrónico». Hay consulta unitaria, múltiple y por fichero CSV de hasta 20.000 registros.
- Confirma que huella, sin certificado, no puede consultar el censo. Y aunque pudiera, consultar NIF inventados sería consultar datos de terceros.

---

## 5. Algoritmos del carácter de control

- **Ministerio del Interior,** [Cálculo del dígito de control del NIF/NIE](https://www.interior.gob.es/opencms/es/servicios-al-ciudadano/tramites-y-gestiones/dni/calculo-del-digito-de-control-del-nif-nie/). **Sin verificar:** la página devuelve 403 a WebFetch, y no he intentado saltarme el bloqueo. **Según la búsqueda:** el número se divide entre 23 y el resto se traduce con la tabla `TRWAGMYFPDXBNJZSQVHLCKE` (0 → T … 22 → E); para el NIE, X, Y y Z se sustituyen por 0, 1 y 2. La página trae un ejemplo resuelto con un número que no es de la AEAT: no lo copio para no meter un NIF fuera de la lista.
- **AEAT, Departamento de Informática Tributaria, «Número de Identificación Fiscal (N.I.F.)», «actualizado a 15 de abril de 2.008»** ([PDF alojado en caib.es](https://www.caib.es/sites/civitasmanualsisuport/f/41519)). Es un documento de la AEAT, pero no lo publica la AEAT en su web y tiene 18 años. **Verificado** como texto; **no es fuente primaria vigente.**
  - Control de las entidades: «numérico (0 a 9) para ent. jurídicas nacionales» y «Alfabético (A,B,C,D,E,F,G,H,I,J) para entidades jurídicas extranjeras, corporaciones locales, organismos públicos y congregaciones religiosas y órganos de la Administración».
  - Personas físicas: «El algoritmo de cálculo del carácter de control del NIF de las personas físicas es exactamente el mismo para todas las configuraciones», y «se aplica sobre un número base, formado por […] los 8 dígitos del DNI o los siete dígitos siguientes a la letra inicial en el resto de los casos».
  - NIE: la letra inicial tiene un «peso […] (0,1,2) para las letras (X,Y,Z)».
  - **No da** la tabla de letras ni el cálculo del control de las entidades.
- **Cálculo del control de las sociedades** (suma de pares más cifras del doble de los impares; control 10 − unidades): **no he encontrado fuente primaria.** Es el algoritmo de uso común. La orden y el RGAT solo dicen «un carácter de control».

---

## 6. Terceros

- **[marcosvil01/verifactu-simulador](https://github.com/marcosvil01/verifactu-simulador)**, README (leído con WebFetch):
  - tiene un censo opcional, «una lista NIF + nombre que hace de censo de la AEAT»; sin él, «cualquier NIF vale»;
  - cada NIF del censo tiene que tener el carácter de control correcto;
  - con censo, un destinatario fuera de él da 1193, y un `ObligadoEmision` fuera de él, 4104;
  - «Los `IDOtro` no se comprueban». **No usa el tipo 07** ni el error 1131. El encargo decía «IDOtro tipo 07, como hace el simulador»: este simulador no lo hace. Lo que sí hace, el censo simulado, es lo que copia el ADR-012.
- **DGT, consulta vinculante V1042/2026, de 13-05-2026** ([reproducción en fiscal-impuestos.com](https://www.fiscal-impuestos.com/sites/fiscal-impuestos.com/files/V1042-2026.pdf), copia del M0; no leída en la base de datos de la DGT): las entidades ficticias en producción son contrarias al reglamento, pero eso «no obsta para que la introducción de entidades o sociedades ficticias o no reales se pueda realizar en situaciones previas a dicho entorno de producción, por ejemplo, en un entorno de pruebas durante los procesos de elaboración de los programas».
- **Issues citados en el [anexo 06](../m0/06-soluciones-existentes.md), §2.2:** el prefijo `ES` lo rechaza la AEAT (OCA#4623) y las minúsculas cambian la huella (mdiago#65). Según la búsqueda del M0; no los he vuelto a abrir.

---

## 7. Búsquedas sin resultado

- **Rango de NIF reservado o ficticio:** no he encontrado ninguno documentado oficialmente. Busqué en la sede de la AEAT, en el BOE (RGAT, Orden EHA/451/2008) y en la web general. La AEAT no dice en ningún documento que `89890001K` y `89890002E` sean ficticios: solo los usa en ejemplos, siempre con los nombres «CERTIFICADO UNO TELEMATICAS» y «CERTIFICADO DOS TELEMATICAS».
- **`89890001K` en la web de la AEAT:** la búsqueda no da ninguna página que explique de dónde sale.

## 8. Prueba de la regla del CI sobre el repositorio actual

Busqué en `huella`, sin modificar nada, todo lo que tiene forma de NIF (con puntos, guiones, espacios o prefijo `ES`, sin distinguir mayúsculas):

- `89890001K`: 35 veces. `89890001k` (minúsculas): 4, en los experimentos de la huella del M0 (`docs/m0/03-huellas.md` y `m0/experimentos-huella.mjs`). `89890002E`: 3.
- Ningún falso positivo. La regla tiene que comparar después de normalizar.

---

## Dudas abiertas

1. **Que `89890001K` y `89890002E` no sean de una persona real.** Tienen la letra correcta y la AEAT no los declara ficticios. Indicios a favor: los nombres de los certificados de prueba y que el cotejo del QR de pruebas encuentra la factura de ejemplo (M0, punto 1). Sin verificar.
2. **Si la AEAT valida contra el censo el NIF del productor.** La descripción de los servicios web dice «Todos los NIFs». Las validaciones v1.2.2 no lo dicen para `SistemaInformatico`. El error 1176 es genérico. No afecta a huella, que no envía nada, pero el simulador tiene que elegir. Propuesta: que lo trate como el resto, con el censo simulado, y anotarlo como supuesto.
3. **Si un repositorio público «pone a disposición» un sistema** (RD art. 3.2) y si producirlo sin declaración es «producción» del art. 201 bis LGT. La lectura del ADR es que no, porque huella no soporta la facturación de nadie y avisa de ello. Es una interpretación nuestra; solo la AEAT o la DGT podrían confirmarla.
4. **El algoritmo del carácter de control**: el de las personas físicas, solo por búsqueda (la página del Interior da 403); el de las sociedades, sin fuente primaria; el reparto de letra o dígito, por un documento de la AEAT de 2008 alojado por terceros. Hay validadores que aceptan las dos formas para algunas letras; no sé cuál aplica hoy la AEAT.
5. **Push protection de GitHub con patrones propios** en un repositorio público personal: no lo he comprobado.
6. **jqwik y el `toString`:** que los contraejemplos se impriman con `toString` es conocimiento general, sin comprobar.
7. **Productor y emisor con el mismo NIF:** no he encontrado ninguna regla que lo impida, y el registro de ejemplo de la AEAT lo hace. Sin verificar en el entorno real.
8. **Persona física como «empresa» de la demo:** los dos NIF válidos tienen forma de DNI. Para la retención de IRPF del 15 % (emisor profesional persona física) encaja; para enseñar una sociedad no hay NIF de ejemplo válido.
