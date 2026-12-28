# M0 · Punto 1 (entorno de pruebas de la AEAT) y normativa

> **14-12-2026: se decidió no pedir el certificado.** huella no envía nada a la AEAT ([ADR-002](../adr/002-entorno-de-pruebas-y-simulador.md)). Los pasos de §A.3 y el guion de §A.4 se quedan por si cambia la decisión.

> Anexo del M0, escrito el 14-12-2026. Lo que aquí es «la carpeta de trabajo» o `<trabajo>\…` eran las descargas de ese día, que no se conservan. Lo que hace falta para seguir está en [`m0/`](../../m0/). El resumen y las decisiones están en [`m0-validacion.md`](../m0-validacion.md).

Fecha: 14-12-2026. No se ha enviado ningún registro a la AEAT, no se ha tocado el almacén de certificados y no se ha modificado nada en `huella`.

**Verificado** = abrí y leí la fuente (descargada en `<trabajo>\descargas\ent-NN-*`). **Según la búsqueda** = sale de resultados de búsqueda o de resúmenes de terceros que no he podido contrastar con la fuente oficial.

Nota de método: la herramienta Read no pudo abrir los PDF porque falta `pdftoppm` en el equipo. Los leí extrayendo el texto con `pdftotext` (viene con Git para Windows). Las páginas que cito son las del propio PDF.

---

## Resumen

| Pregunta | Respuesta corta | Estado |
|---|---|---|
| ¿Basta un certificado de persona física de la FNMT? | Sí, si va contra `prewww1.aeat.es`. `prewww10` (sello) no lo admite | Verificado |
| ¿Hace falta alta o registro previo? | No. El portal de pruebas es «totalmente libre» con certificado | Verificado |
| ¿Qué NIF vale como `IDEmisorFactura`? | Solo el NIF de la cabecera (`ObligadoEmision`), que tiene que estar en el censo. El titular del certificado debe ser ese obligado, su apoderado, su colaborador social o su sucesor | Verificado (docs). El comportamiento real, sin probar |
| ¿Empresas inventadas? | No se pueden enviar a la AEAT por ninguna vía. Solo el propio NIF del usuario | Deducido de lo verificado |
| ¿NIF de destinatario? | Tiene que estar en el censo. Si no, se rechaza el registro (1193) o, usando `IDOtro` con `IDType 07`, se acepta con errores (solo para personas físicas) | Verificado (docs). En pruebas también, según foros |
| ¿Simplificadas sin destinatario? | Sí: `F2` no puede llevar `Destinatarios`, con un máximo de 3.000 € (+10) | Verificado |
| ¿Cotejo del QR en pruebas? | Público, sin certificado, con `formato=json`. Busca en la base de datos de pruebas por NIF, serie, fecha e importe | Verificado (lo probé con el ejemplo oficial) |
| RDL 15/2025 | BOE-A-2025-24446, BOE núm. 290 de 03-12-2025 | Verificado |
| ¿Nuevo aplazamiento? | **Sí, publicado:** RDL 43/2026, de 24 de noviembre (BOE-A-2026-24701). La fecha pasa a ser el **6-10-2028** para todos. Pendiente de convalidación | Verificado en el BOE y en la AEAT |

---

## A. Entorno de pruebas

### A.1 Documentos leídos y versiones

| Documento | Versión y fecha | Dónde | Notas |
|---|---|---|---|
| Índice «Sistemas Informáticos de Facturación y Sistemas VERI\*FACTU» | Consultado el 14-12-2026 | https://www.agenciatributaria.es/AEAT.desarrolladores/Desarrolladores/_menu_/Documentacion/Sistemas_Informaticos_de_Facturacion_y_Sistemas_VERI_FACTU/Sistemas_Informaticos_de_Facturacion_y_Sistemas_VERI_FACTU.html | Sigue enlazando la descripción de los servicios web **v1.0.3**: no hay una más nueva. Las FAQ aparecen como «actualizado 14-12-2026, 780 KB», pero el PDF que se sirve es la v1.3 del 04-12-2025 (691.549 bytes, Last-Modified 10-12-2025). La nueva versión aún no se ha propagado o el enlace no se ha actualizado. Hay que volver a mirarlo |
| Descripción de los servicios web | **v1.0.3**, 28-07-2025 (Last-Modified 14-10-2025) | https://www.agenciatributaria.es/static_files/AEAT_Desarrolladores/EEDD/IVA/VERI-FACTU/Veri-Factu_Descripcion_SWeb.pdf | Verificado |
| WSDL `SistemaFacturacion.wsdl` (pruebas y producción) | Pruebas Last-Modified 24-03-2025. Producción 01-10-2025. **Contenido idéntico** | prewww2 y www2 (ver A.1.2) | Verificado. **Se descargan sin certificado** (fuentes.md dice lo contrario) |
| XSD de pruebas (`SuministroInformacion`, `SuministroLR`, `ConsultaLR`, `RespuestaSuministro`, `RespuestaConsultaLR`, `EventosSIF`) | — | `https://prewww2.aeat.es/static_files/common/internet/dep/aplicaciones/es/aeat/tikeV1.0/cont/ws/<archivo>` | Verificado: **se descargan sin certificado** (200 OK) |
| Validaciones y errores | **v1.2.2**, 08-04-2026 | https://www.agenciatributaria.es/static_files/AEAT_Desarrolladores/EEDD/IVA/VERI-FACTU/Validaciones_Errores_Veri-Factu.pdf | Verificado |
| Lista de códigos de error `errores.properties` | Last-Modified 30-07-2026 | https://prewww2.aeat.es/static_files/common/internet/dep/aplicaciones/es/aeat/tikeV1.0/cont/ws/errores.properties | Verificado (ISO-8859-1) |
| Especificaciones del QR | v0.5.0, 10-12-2025 | https://www.agenciatributaria.es/static_files/AEAT_Desarrolladores/EEDD/IVA/VERI-FACTU/DetalleEspecificacTecnCodigoQRfactura.pdf | Verificado |
| FAQ de desarrolladores | v1.3, 04-12-2025 (el PDF servido) | https://www.agenciatributaria.es/static_files/AEAT_Desarrolladores/EEDD/IVA/VERI-FACTU/FAQs-Desarrolladores.pdf | Verificado |
| Portal de Pruebas Externas | Last-Modified 01-12-2026 | https://preportal.aeat.es | Verificado |
| Anuncio «Renovación del certificado electrónico del dominio aeat.es» | 01-12-2026 | https://www.agenciatributaria.es/AEAT.desarrolladores/Desarrolladores/Novedades/2026/Diciembre/Renovacion_del_certificado_electronico_del_dominio_aeat_es_.shtml | Verificado |

#### A.1.1 Quién puede enviar y con qué certificado (descripción v1.0.3)

- §4.1 (pág. 13): «La remisión a través del servicio web podrá ser efectuada por el obligado tributario, un apoderado suyo a este trámite o un colaborador social, que deberá disponer de un certificado electrónico cualificado reconocido. Todos los NIFs se tienen que validar contra la "Base de Datos Centralizada de la AEAT".»
- §4.3 (pág. 14): «Certificado: Las aplicaciones que envían información a los servicios web deberán autenticarse con certificado electrónico cualificado reconocido.»
- §2.4, versión 0.4.0 (pág. 8): se añade el campo `<Representante>` en la cabecera para la «Colaboración social transitiva» (obligado → asesor → plataforma que envía con su propio certificado).
- §6.2.6 (pág. 28): ejemplo de SOAP Fault «Codigo[4104].El NIF del titular en la cabecera no está identificado».
- §6.6 (pág. 44): la remisión voluntaria y la remisión por requerimiento tienen URL distintas y son sistemas distintos, que no comparten registros.

#### A.1.2 Direcciones exactas

WSDL (descripción §7.1 y §8.1, págs. 48 y 50). Verificado:

- Pruebas: `https://prewww2.aeat.es/static_files/common/internet/dep/aplicaciones/es/aeat/tikeV1.0/cont/ws/SistemaFacturacion.wsdl`
- Producción: `https://www2.agenciatributaria.gob.es/static_files/common/internet/dep/aplicaciones/es/aeat/tikeV1.0/cont/ws/SistemaFacturacion.wsdl`

**Endpoints**, sacados del propio WSDL (`<wsdl:service>`). Verificado:

| Puerto | Uso | URL |
|---|---|---|
| `SistemaVerifactuPruebas` | **VERI\*FACTU, pruebas** (certificado de persona física o de representante) | `https://prewww1.aeat.es/wlpl/TIKE-CONT/ws/SistemaFacturacion/VerifactuSOAP` |
| `SistemaVerifactuSelloPruebas` | VERI\*FACTU, pruebas, **certificado de sello** | `https://prewww10.aeat.es/wlpl/TIKE-CONT/ws/SistemaFacturacion/VerifactuSOAP` |
| `SistemaRequerimientoPruebas` | No VERI\*FACTU (requerimiento), pruebas | `https://prewww1.aeat.es/wlpl/TIKE-CONT/ws/SistemaFacturacion/RequerimientoSOAP` |
| `SistemaRequerimientoSelloPruebas` | Ídem, con sello | `https://prewww10.aeat.es/wlpl/TIKE-CONT/ws/SistemaFacturacion/RequerimientoSOAP` |
| `SistemaVerifactu` | VERI\*FACTU, **producción** (no usar) | `https://www1.agenciatributaria.gob.es/wlpl/TIKE-CONT/ws/SistemaFacturacion/VerifactuSOAP` |
| `SistemaVerifactuSello` | VERI\*FACTU, producción, sello (no usar) | `https://www10.agenciatributaria.gob.es/wlpl/TIKE-CONT/ws/SistemaFacturacion/VerifactuSOAP` |
| `SistemaRequerimiento` / `…Sello` | Requerimiento, producción (no usar) | `https://www1…/RequerimientoSOAP` y `https://www10…/RequerimientoSOAP` |

- Operaciones del puerto VERI\*FACTU: `RegFactuSistemaFacturacion` (alta y anulación) y `ConsultaFactuSistemaFacturacion`. SOAP 1.1 *document/literal*, con `soapAction=""`.
- Cotejo del QR (especificaciones del QR v0.5.0, §5.1, pág. 10): pruebas `https://prewww2.aeat.es/wlpl/TIKE-CONT/ValidarQR?nif=…&numserie=…&fecha=DD-MM-AAAA&importe=…`; producción `https://www2.agenciatributaria.gob.es/wlpl/TIKE-CONT/ValidarQR?…`. Para sistemas no VERI\*FACTU, `…/ValidarQRNoVerifactu`.
- El Portal de Pruebas Externas (https://preportal.aeat.es) dice: «https://prewww2.aeat.es equivalente en cuanto a requisitos a https://www2.agenciatributaria.gob.es», «https://prewww1.aeat.es equivalente … a https://www1.agenciatributaria.gob.es» y «prewww10.aeat.es (pruebas de Web Services para Contribuyentes con certificado de sello) equivalente … a https://www10.agenciatributaria.gob.es». Verificado.

#### A.1.3 Lo que acepta el TLS del entorno de pruebas (verificado con `openssl s_client`, sin certificado de cliente y sin enviar nada)

- `prewww1.aeat.es` pide certificado de cliente y anuncia como CA aceptadas, entre otras, **«AC FNMT Usuarios»** y **«AC USUARIOS G2»** (las que emiten el certificado de persona física de la FNMT), «AC REPRESENTACIÓN G2», «AC Representación» y «AC DNIE 004/005/006». En total, 103 nombres de CA.
- `prewww10.aeat.es` (sello) **no** anuncia «AC FNMT Usuarios» ni «AC USUARIOS G2». De la FNMT solo aparecen «AC ENTIDADES G2», «AC Componentes Informáticos», «AC Sector Público» y «AC Representación». Un certificado de persona física tiene que ir a `prewww1`.
- Sin certificado, los estáticos de `prewww1` devuelven 403: «Error de identificación. No se detecta certificado electrónico». Los de `prewww2` se sirven sin certificado.
- El certificado de servidor de pruebas, renovado el 10-12-2026, es `CN=*.aeat.es`, emitido por Sectigo Public Server Authentication CA OV R36 → Sectigo Public Server Authentication Root R46 → **USERTrust RSA Certification Authority**, y caduca el 04-06-2027. La AEAT publica las CA en el anuncio del 01-12-2026: `…/static_files/AEAT_Desarrolladores/EEDD/2026/CERT_P/CA_ROOT.cer`, `CAINTERMEDIA1.cer`, `CAINTERMEDIA2.cer` y `CER_aeat.es.cer`. Verificado. Que USERTrust RSA esté en el `cacerts` del JDK lo sé por conocimiento general, **sin comprobar** (no hay JDK instalado).

### A.2 Respuestas

#### 1. ¿Basta un certificado de persona física de la FNMT? ¿Hace falta alta o registro?

**Sí basta, y no hace falta darse de alta.**

- Portal de Pruebas Externas (verificado): «Este portal tiene por finalidad facilitar las pruebas de presentación y consulta de declaraciones tributarias a los usuarios externos de la Agencia Tributaria, **de forma totalmente libre, con la única condición de autenticarse mediante un certificado electrónico**. Las declaraciones presentadas a través de este Portal se guardan en una Base de Datos del entorno de pruebas de la AEAT, sin que en ningún caso tengan trascendencia tributaria.» Y también: «este entorno solo se debe utilizar para realizar este tipo de pruebas puntuales y en ningún caso para realizar pruebas masivas … Si se detectan usos que se consideren abusivos se podrán adoptar medidas para bloquear el acceso.»
- FNMT, FAQ «Certificados electrónicos válidos para el sistema VERI\*FACTU» (verificado, https://www.sede.fnmt.gob.es/preguntas-frecuentes/certificado-de-representante/-/asset_publisher/eIal9z2VE0Kb/content/certificados-electr%C3%B3nicos-v%C3%A1lidos-para-el-sistema-veri*factu): «Los certificados admitidos pueden ser de persona física o representante que se validen en la plataforma @firma. Asimismo, se admiten los certificados cualificados de sello electrónico y sello de entidad … para realizar la presentación mediante Web Service». Y: «Los programas que … se autentican con el certificado de Sello de Entidad, deben de apuntar al endpoint especifico destinado para las remisiones con este tipo de certificado».
- TLS de `prewww1`: acepta las CA de persona física de la FNMT (A.1.3).
- La FAQ de desarrolladores v1.3, nº 3 (pág. 7) y nº 11 (pág. 21), habla de «certificado electrónico cualificado válido» para que un sistema esté operativo. No menciona ningún registro previo.
- Matices:
  - El NIF de `ObligadoEmision` «debe estar identificado en la AEAT» (validaciones v1.2.2, §3.1.1.1). Si es una persona física, hay que informar también `NombreRazon` (error 1282: «Si el NIF de la cabecera es persona fisica se debe informar tambien de su NombreRazon»).
  - Varias librerías dicen que el nombre tiene que coincidir con el del censo, o salta el error 4104 (Invopop y eseperio/verifactu-php, **según la búsqueda**).
  - **Sin comprobar:** si una persona física que no está dada de alta en el censo de empresarios (036/037) pasa la validación. Las validaciones solo exigen que esté «identificado». Lo dirá la prueba.
- «No hay certificados de prueba gratuitos»: la guía de certificados de eloi24/verifactu-sdk (abierta, https://eloi24.github.io/verifactu-sdk/guide/certificates) dice: «There is no separate free test certificate to request». El resumen del buscador decía lo contrario, así que es un ejemplo de por qué no hay que fiarse de los resúmenes.

#### 2. ¿Qué NIF acepta como `IDEmisorFactura`?

**Solo el del obligado de la cabecera, que tiene que estar en el censo. El certificado tiene que ser de ese obligado o de quien lo represente legalmente.**

- Validaciones v1.2.2, §3.1.3.1 (pág. 8): «El NIF del campo IDEmisorFactura debe ser el mismo que el del campo NIF de la agrupación ObligadoEmision del bloque Cabecera». Error 1108. Lo mismo para `IDEmisorFacturaAnulada` en las anulaciones.
- §3.1.1 (pág. 7): `ObligadoEmision` y `Representante` «deben estar identificados en la AEAT».
- `errores.properties`, códigos que rechazan **el envío completo**:
  - 4104: «el valor del campo NIF del bloque ObligadoEmision no está identificado».
  - **4112: «El titular del certificado debe ser Obligado Emisión, Colaborador Social, Apoderado o Sucesor»**.
  - 4110: «Error técnico al comprobar los apoderamientos».
  - 4123 y 4124: NIF o nombre del `Representante` no identificados.
- Apoderamiento y colaboración social (FAQ v1.3, nº 16, págs. 31 a 34):
  - Se puede enviar en nombre de terceros «a través de la figura de la colaboración social … o del apoderamiento».
  - Las empresas de software firman el **Convenio 17**.
  - El obligado otorga la representación con el modelo del anexo II (Resolución de 18-12-2024, BOE de 31-12-2024).
  - Todo esto exige obligados reales, que estén en el censo y que otorguen la representación.
- **Consecuencia para la demo multiempresa:** las empresas inventadas no pasan la cabecera (4104 o 4116) y, aunque tuvieran un NIF real, el certificado del usuario no está apoderado (4112). En el entorno de pruebas real solo se puede enviar como **«empresa = el propio usuario, persona física»**. El resto de empresas de la demo tienen que ir al simulador (ADR-002). Es un plan híbrido.
- Experiencias (Sage Community Hub, abiertas con WebFetch, así que **verificado como texto del foro**, no como fuente oficial):
  - Un usuario que inventó el NIF de su empresa de pruebas recibió 4116 («formato incorrecto»). La respuesta marcada como válida dice que la empresa de prueba tiene que usar un CIF real, y que las facturas «tambien tienen que ser con datos de cif reales» porque, si no, se rechazan. https://communityhub.sage.com/es/sage-50/f/discusion-general/257637/error-codigo-4116-en-la-respuesta-al-certificar-factura-de-pruebas
  - Otro hilo (**según la búsqueda**, sin abrir): «El NIF que pongas a la empresa de pruebas ha de coincidir con el NIF al que se ha expedido el certificado y el nombre de empresa también ha de coincidir.» https://communityhub.sage.com/es/sage-200/f/gestion-comercial/253276/error-validacion-de-nif-verifactu
- Contexto (verificado en una reproducción de fiscal-impuestos.com, no en la base de datos de la DGT): la consulta vinculante **V1042/2026, de 13-05-2026**, dice que un software VERI\*FACTU no puede tener entidades ficticias en producción, pero que «sí pueden utilizarse durante el desarrollo del software, siempre que permanezcan en entornos de prueba independientes». Respalda que la demo con empresas inventadas viva en un entorno de demostración aparte. https://www.fiscal-impuestos.com/sites/fiscal-impuestos.com/files/V1042-2026.pdf

#### 3. ¿Qué NIF acepta como destinatario? ¿Censo también en pruebas? ¿Simplificadas?

- **Censo:** la descripción §4.1 dice «Todos los NIFs». El portal de pruebas dice que `prewww1` es «equivalente en cuanto a requisitos» a producción. Ningún documento oficial dice que en pruebas se relaje la validación. Las experiencias de Sage (arriba) dicen que en PRE se rechazan los CIF inventados. La guía de pruebas de verifactu-php (**según la búsqueda**; la página dio 404 al abrirla) dice que el entorno de preproducción comprueba el censo.
- **Reglas del destinatario** (validaciones v1.2.2, §3.1.3, apartado 13, págs. 9 y 10, y `errores.properties`):
  - `F1`, `F3`, `R1` a `R4`: `Destinatarios` es obligatorio.
  - Con `<NIF>`, «el NIF debe estar identificado y ser distinto del NIF ObligadoEmision». Si no, error **1193**, que **rechaza el registro**.
  - Con `IDOtro` + `IDType 07` («No censado») + `CodigoPais ES`, el registro se **acepta con errores** y luego hay que subsanarlo (§4.3.1, pág. 21; código 2001). Esto solo vale si el ID es el NIF de una persona física (error 1131).
  - `IDType 02` (NIF-IVA) solo vale para destinatarios de la UE, y además tiene que estar identificado.
- **Simplificadas:** «Si TipoFactura es "F2" o "R5", la agrupación Destinatarios no puede estar cumplimentada» (pág. 9). Límite de `F2`: suma de bases y cuotas ≤ 3.000 €, con un margen de +10 € (§15.8, pág. 14). Sí sirven para probar sin destinatario: el único NIF que se valida entonces es el del emisor (y el del productor en `SistemaInformatico`, si se pone con `<NIF>`).
- **Pista sin comprobar:** el ejemplo oficial del QR usa el NIF `89890001K`, que tiene la letra de control correcta, y su factura de ejemplo **existe** en la base de datos de pruebas (ver punto 4). Puede que sea un NIF de pruebas del censo de pruebas que sirva como destinatario. Hay que probarlo (prueba B3 del guion).

#### 4. ¿Cómo funciona el cotejo del QR en pruebas?

- Especificaciones del QR v0.5.0:
  - §5.1 (pág. 10): URL de pruebas `https://prewww2.aeat.es/wlpl/TIKE-CONT/ValidarQR?nif=…&numserie=…&fecha=DD-MM-AAAA&importe=…`.
  - §7: parámetros opcionales `idioma` (gl, ca, eu, es, va o en) y `formato=json`, que «nunca podrá incorporarse en la «URL» que va en el código «QR»».
  - §9: respuestas `resultado` `00` «Encontrada», `01` «No encontrada» (no consta o está anulada) y `02` «No contrastable» (sistemas no VERI\*FACTU). Los errores devuelven `status: KO`.
- **Probado hoy** (GET sin certificado, con los datos de ejemplo del propio documento; respuestas en `descargas\ent-26-cotejo-qr-pruebas`):
  - `nif=89890001K&numserie=12345678-G33&fecha=01-09-2024&importe=241.4&formato=json` → `{"status":"OK","mensaje":"Encontrada",…,"resultado":"00",…,"importe":"241.40"}`
  - El mismo con `numserie=ZZ-NOEXISTE-0001` → `"No encontrada"`, `"01"`.
  - El mismo con `importe=241.5` → `"No encontrada"`.
  - Conclusión: el cotejo de pruebas es público, no pide certificado y compara **NIF, serie y número, fecha e importe** con la base de datos de pruebas. Los registros que el usuario envíe a pruebas tendrían que aparecer como «Encontrada», y tras anularlos, como «No encontrada». Esto último está **sin probar**.
  - La versión HTML de la respuesta enlaza a `pre-sede.agenciatributaria.gob.aeat` (un dominio interno). Es un detalle visual del entorno de pruebas.
- El portal de pruebas también tiene, con certificado, la «Aplicación de facturación de la AEAT» y la «Consulta de registros de facturación» de pruebas. Enlaces que pasan por `https://prewww1.aeat.es/wlpl/OVCT-CXEW/DialogoRepresentacion?ref=…`, el diálogo para elegir si se actúa en nombre propio o como representante.

### A.3 Cómo conseguir el certificado de persona física de la FNMT (Windows 11, a 14-12-2026)

Fuente: sede de la FNMT, páginas descargadas hoy (verificado salvo que se indique otra cosa). Índice: https://www.sede.fnmt.gob.es/certificados/persona-fisica. Hay cuatro vías: videoidentificación, acreditación presencial, DNIe y app móvil.

| Vía | Coste | Tiempo | Requisitos | Encaje con Java en el PC |
|---|---|---|---|---|
| **Videoidentificación** | **2,99 € + impuestos** (≈3,62 € con un IVA del 21 %, cálculo mío). «El certificado no tiene coste» | «En aproximadamente 48 horas hábiles» se aprueba o rechaza | «Será necesario el DNI electrónico vigente» y un móvil para escanear el QR | Bueno: se descarga en el mismo PC y se exporta |
| **Acreditación presencial** | Gratis (la lista de precios solo cobra la videoidentificación) | Lo que tarde la cita. Descarga «aproximadamente 1 hora después» de acreditarse (otra página de la FNMT dice «inmediatamente disponible») | DNI, pasaporte o carné de conducir, y el código de solicitud. «En las oficinas de la AEAT, Seguridad Social y en otras oficinas se requiere de cita previa». No se puede hacer en Correos | Bueno |
| **DNIe** | Gratis | Descarga «aproximadamente 1 hora después de la solicitud» | «DNIe válido, no revocado y … lector de DNIe», con los certificados del DNIe vigentes y el PIN. Con un Android NFC como lector, hay que usar Firefox | Bueno, si ya tiene lector y PIN |
| App móvil (Android o iOS) | La videoidentificación cuesta 2,99 € + impuestos. Presencial y DNIe, gratis | 48 h hábiles con videoidentificación | Solo DNI vigente para la videoidentificación | Malo: el certificado se queda en el móvil. Además, «se autorevocará el anterior, ya que solo se puede disponer de un único certificado de persona física por ciudadano» |

Otros datos de la FNMT:

- Solo mayores de 18 años o menores emancipados.
- El «DNI digital» lo deben aceptar las oficinas desde el 2-4-2026.
- La renovación se puede hacer desde 60 días antes de que caduque (FAQ 1158).
- **El periodo de validez no aparece** en las páginas leídas (por conocimiento general, 4 años; sin comprobar).

**Vía recomendada:** si el DNIe tiene los certificados activos, conoce el PIN y tiene lector (o Android con NFC), la **vía DNIe** (gratis, descarga «aproximadamente 1 hora después de la solicitud»). Si no, la **videoidentificación** (≈3,62 €, sin cita ni desplazamiento, unas 48 h hábiles). La presencial también es gratis, pero depende de conseguir cita.

#### Pasos en Windows 11 (vía de videoidentificación; las otras solo cambian el paso 3)

1. **Configuración previa** (https://www.sede.fnmt.gob.es/certificados/persona-fisica/obtener-certificado-video-identificacion/configuracion-previa):
   - Instalar el **Configurador FNMT-RCM 5.1.3 para Windows de 64 bits** (`https://descargas.cert.fnmt.es/Windows/Configurador_FNMT_5.1.3_64bits.exe`). Genera las claves en el equipo.
   - Usar la última versión de Edge, Chrome o Firefox.
   - La FNMT avisa: «No formatear el ordenador, entre el proceso de solicitud y el de descarga del certificado» y «Se debe realizar todo el proceso de obtención desde el mismo equipo y mismo usuario». También: «Los antivirus y proxies pueden impedir el uso de esta aplicación».
2. **Solicitud** (`…/solicitar-certificado`): rellenar el formulario. Que pide el NIF, el primer apellido y el correo lo sé por conocimiento general, **sin comprobar**: el formulario va en un iframe de `apuc20.sede.fnmt.gob.es`. La página de la vía DNIe avisa de que la aplicación pide una contraseña nueva que se usará en la descarga y que, si se olvida, «no se podrá recuperar». En las otras vías, sin comprobar. Al terminar llega por correo un **código de solicitud** (verificado).
3. **Acreditación** (`…/acreditar-identidad`): escanear con el móvil el QR que sale en pantalla y hacer la videollamada con el DNI vigente. Pagar los 2,99 € + impuestos. Esperar el correo de aprobación (unas 48 h hábiles).
   - Vía presencial: ir con cita a una oficina de acreditación (localizador http://mapaoficinascert.appspot.com) con el documento de identidad y el código.
   - Vía DNIe: identificarse con el DNIe en la propia solicitud.
4. **Descarga** (`…/descargar-certificado`): «debes usar el mismo ordenador y el mismo usuario con el que realizaste la Solicitud». Introducir el NIF, el primer apellido y el código. El certificado se instala en el almacén personal de Windows y la FNMT recomienda hacer copia de seguridad.
5. **Exportar a .p12** (FNMT, FAQ 1551 «¿Cómo puedo exportar un certificado en EDGE?», leída con WebFetch):
   - Edge → Configuración → buscar «Certificados» → «Administrar certificados» → pestaña «Personal» → elegir el certificado → «Exportar».
   - En el asistente, marcar «Exportar la clave privada» y dejar el formato por defecto (PKCS #12, `.pfx`).
   - Poner una contraseña, elegir la ruta y terminar.
   - La FNMT avisa de que el archivo lleva la clave privada y no hay que dárselo a nadie.
   - Lo mismo se puede hacer con `certmgr.msc` → Personal → Certificados → Todas las tareas → Exportar (esto lo sé por conocimiento general). `.pfx` y `.p12` son el mismo formato: basta con renombrarlo.
   - Cuidados: guardarlo **fuera del repo**, añadir `*.p12` y `*.pfx` al `.gitignore` y pasar la contraseña por una variable de entorno.
6. **Usarlo desde Java** (por conocimiento general de la JDK, sin probar aquí porque **no hay JDK instalado**: `java` no está en el PATH):
   - Comprobar el archivo: `keytool -list -v -storetype PKCS12 -keystore C:\certs\huella.p12`, que muestra el alias, el titular y la caducidad.
   - Opción rápida, con propiedades de la JVM: `-Djavax.net.ssl.keyStore=C:\certs\huella.p12 -Djavax.net.ssl.keyStoreType=PKCS12 -Djavax.net.ssl.keyStorePassword=%P12_PASS%`.
   - Opción recomendada para la aplicación: crear un `SSLContext` propio y pasárselo a `HttpClient` o al cliente SOAP:
     ```java
     KeyStore ks = KeyStore.getInstance("PKCS12");
     try (var in = Files.newInputStream(Path.of(p12))) { ks.load(in, pass); }
     var kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
     kmf.init(ks, pass);
     var ctx = SSLContext.getInstance("TLS");
     ctx.init(kmf.getKeyManagers(), null, null); // truststore por defecto (cacerts)
     var http = HttpClient.newBuilder().sslContext(ctx).build();
     ```
   - Alternativa sin exportar: `KeyStore.getInstance("Windows-MY")` (proveedor SunMSCAPI) usa el certificado directamente desde el almacén de Windows.
   - Si aparece «PKIX path building failed», importar `CA_ROOT.cer`, `CAINTERMEDIA1.cer` y `CAINTERMEDIA2.cer` (anuncio del 01-12-2026) en un truststore propio.

### A.4 Guion de la prueba del punto 1 (para cuando haya certificado; no ejecutado)

**Requisitos:** certificado instalado en Edge o Chrome y exportado a `.p12`. Para el paso 3, JDK 25. Esperar el `TiempoEsperaEnvio` que devuelva cada respuesta (60 s al principio) antes del siguiente envío. Hacer pocos envíos: el portal avisa de bloqueos por uso abusivo, y existe el error 4141 («acceso … suspendido temporalmente»).

**Herramientas, de menos a más montaje:**

1. **Cliente de servicio web de la AEAT en el navegador:** Portal de Pruebas → VERI\*FACTU → Presentación → «Cliente de servicio web» (`https://prewww1.aeat.es/static_files/common/internet/dep/explotacion/ws/ClienteWSAEAT_OPC.html?OPC=/static_files/common/internet/dep/aplicaciones/es/aeat/tikeV1.0/cont/ws/opciones.js`). Usa el certificado del navegador y no hace falta instalar nada. Sin certificado da 403, así que su interfaz exacta está **sin ver**.
2. **curl.exe:** los dos curl del equipo (8.23.0 de System32 y 8.22.0 de Git) usan **Schannel**, que no carga archivos PFX. Según el manual de curl: «Loading PFX is not supported; you can import it to a store first». Hay que referirse al certificado del almacén por su huella:
   ```
   curl.exe --cert "CurrentUser\MY\<huella-sha1>" -H "Content-Type: text/xml; charset=UTF-8" -H "SOAPAction: \"\"" --data-binary @alta-f2.xml -o resp-alta-f2.xml https://prewww1.aeat.es/wlpl/TIKE-CONT/ws/SistemaFacturacion/VerifactuSOAP
   ```
   Para usar directamente el `.p12` hace falta un curl compilado con OpenSSL (`--cert-type P12 --cert huella.p12:pass`), que no está instalado.
3. **SoapUI:** importar el WSDL de pruebas. En Preferences → SSL Settings → KeyStore, poner el `.p12` y su contraseña. Elegir el endpoint `SistemaVerifactuPruebas`.
4. **Java 25** con el `SSLContext` de A.3.6. Es la base del cliente real.

Antes de cada envío, **validar el XML contra los XSD** de pruebas (están descargados en `descargas\ent-05…ent-10`).

**Datos fijos de todas las pruebas** (estructura del ejemplo de la descripción §9.1.1.1, págs. 53 a 55):

- `Cabecera/ObligadoEmision`: `NIF` del usuario y `NombreRazon` tal como figura en el censo. Probar primero con el formato del CN del certificado («APELLIDO1 APELLIDO2 NOMBRE»).
- `IDVersion` = `1.0`. `FechaExpedicionFactura` = el día del envío (no puede ser futura ni anterior al 28-10-2024).
- `SistemaInformatico`:
  - `NombreRazon` y `NIF` del productor (el usuario).
  - `NombreSistemaInformatico` = `huella`. `IdSistemaInformatico` = `HU` (dos caracteres: letras mayúsculas o dígitos). `Version` = `0.0.1`. `NumeroInstalacion` = `1`.
  - `TipoUsoPosibleSoloVerifactu` = `S`. `TipoUsoPosibleMultiOT` = `S`. `IndicadorMultiplesOT` = `N`.
- `FechaHoraHusoGenRegistro` = la hora actual con huso (`+01:00`). `TipoHuella` = `01`. `Huella` calculada según la especificación v0.1.2.
- Series de prueba identificables: `M0-2026-0001`, `M0-2026-0002`…

**Pruebas:**

| # | Qué enviar | Qué se espera según los documentos | Qué anotar |
|---|---|---|---|
| 0 | Abrir el cliente web del portal de pruebas con el navegador | Sin 403 | Si el certificado se acepta. Captura del diálogo de representación |
| A | Alta **F2** `M0-2026-0001`, sin `Destinatarios`, `PrimerRegistro` = `S`, base 10, tipo 21, cuota 2.1, `CuotaTotal` 2.1, `ImporteTotal` 12.1, `ClaveRegimen` 01, `CalificacionOperacion` S1 | `EstadoEnvio` `Correcto`, `CSV`, `TiempoEsperaEnvio` 60, `EstadoRegistro` `Correcto` | Estado HTTP, `EstadoEnvio`, `CSV`, `TiempoEsperaEnvio`, `EstadoRegistro`, `CodigoErrorRegistro` y su descripción, `TimestampPresentacion`. Guardar la respuesta completa (anonimizar el NIF antes de llevarla al repo). Si falla: ¿4104 (nombre), 4112, 1282? |
| A2 | Reenviar exactamente el mismo XML | Registro `Incorrecto` por duplicado, con `EstadoRegistroDuplicado` e `IdPeticionRegistroDuplicado` | El código y el texto exactos del duplicado (el simulador tiene que imitarlos) |
| A3 | Cotejo QR `…/ValidarQR?nif=<NIF>&numserie=M0-2026-0001&fecha=<hoy>&importe=12.10&formato=json` | `resultado` `00` «Encontrada» | La respuesta JSON y el formato del importe (¿`12.1` o `12.10`?) |
| B1 | Alta **F1** `M0-2026-0002`, encadenada con A (`RegistroAnterior` con la huella de A), destinatario con `<NIF>` **inventado pero con la letra correcta** (no usar NIF de personas reales) | Registro `Incorrecto`, error 1193 | Código, y si el envío queda `ParcialmenteCorrecto` o `Incorrecto` |
| B2 | Lo mismo con `IDOtro`, `CodigoPais` ES, `IDType` 07 y el mismo ID | `AceptadoConErrores` (2001 o similar) | Código y estado. Confirma si las empresas cliente de la demo pueden ir «no censadas» |
| B3 | Lo mismo con destinatario `<NIF>89890001K</NIF>` (el NIF de los ejemplos oficiales) | Desconocido | Si se acepta: hay un NIF de pruebas utilizable como cliente |
| C | Envío con `ObligadoEmision` = NIF **inventado** de una sociedad (formato válido) | SOAP Fault 4104, 4112 o 4116; se rechaza todo el envío | El código. Confirma que la demo multiempresa no puede ir a la AEAT |
| D | Anulación de `M0-2026-0001` (`RegistroAnulacion`, encadenada con el último registro aceptado) | `Correcto` | Estados. Después repetir A3: se espera `01` «No encontrada» (QR §9.1.2: «anulada») |
| E | `ConsultaFactuSistemaFacturacion` del ejercicio y periodo de hoy, como `ObligadoEmision` | Lista de los registros de A, B y D | Lo que devuelve y cómo pagina |

**Resultado para la tabla de m0-validacion.md:** «Acceso: sí o no. NIF emisor: solo el propio. Destinatarios: …. QR: …», con la fecha, y la decisión del ADR-002 (lo más probable: un modelo híbrido, con la AEAT de pruebas para la empresa del propio usuario y el simulador para las empresas inventadas y para la demo pública).

### A.5 Correcciones para los documentos de huella (no aplicadas, solo propuestas)

- `fuentes.md`: los WSDL y XSD **no piden certificado** (se descargan de `prewww2` y `www2` sin él). Añadir la versión **v1.2.2 (08-04-2026)** de validaciones y errores. Las FAQ anuncian una actualización del 14-12-2026 que aún no se sirve.
- `m0-validacion.md`, punto 1: el envío no va a `prewww2` sino a **`prewww1`** (`/wlpl/TIKE-CONT/ws/SistemaFacturacion/VerifactuSOAP`). `prewww2` es para el WSDL, los XSD y el QR. «Descargar el WSDL con el certificado» ya no hace falta.
- `propuesta.md`, «Problema» y «Riesgos»: el aplazamiento a 2028 **ya está publicado** (ver B.2).

---

## B. Normativa

### B.1 Real Decreto-ley 15/2025, de 2 de diciembre (verificado en el BOE)

- **BOE-A-2025-24446.** «BOE» núm. 290, de 3 de diciembre de 2025, págs. 157601 a 157607. En vigor desde el 04-12-2025.
- Enlace: https://www.boe.es/buscar/doc.php?id=BOE-A-2025-24446 · ELI: https://www.boe.es/eli/es/rdl/2025/12/02/15
- La disposición final primera da nueva redacción a la disposición final cuarta del RD 1007/2023: los obligados del art. 3.1.a), antes del 1-1-2027; el resto, antes del 1-7-2027.
- Referencias posteriores: convalidación por Resolución de 11-12-2025 (BOE-A-2025-25695) y «Recurso 1586/2026 promovido contra la disposición final 3» (BOE-A-2026-7634), que es la de régimen local y no la de VERI\*FACTU.

### B.2 ¿Hay un nuevo aplazamiento publicado? **Sí: publicado en el BOE y en vigor, pendiente de convalidación**

- **Real Decreto-ley 43/2026, de 24 de noviembre** (prórroga del impuesto sobre el margen de intereses, medidas para autónomos y otras): **BOE-A-2026-24701**, «BOE» núm. 293, de 25-11-2026, págs. 159905 a 159936. En vigor desde el 26-11-2026. https://www.boe.es/buscar/doc.php?id=BOE-A-2026-24701 · ELI https://www.boe.es/eli/es/rdl/2026/11/24/43 (verificado).
  - La disposición final primera da otra redacción a la disposición final cuarta del RD 1007/2023: «los obligados tributarios a que se refiere el artículo 3.1 deberán tener adaptados los sistemas informáticos … cuando se produzca el transcurso del plazo previsto en la letra b) del apartado 1 de la disposición final cuarta del Real Decreto 238/2026, de 25 de marzo».
  - **Desaparece la distinción** entre sociedades y el resto: hay una sola fecha.
  - Los productores siguen con la regla de los nueve meses. Los sistemas con contratos de mantenimiento plurianual, en la nueva fecha.
- **Real Decreto 238/2026, de 25 de marzo** (factura electrónica obligatoria entre empresas): BOE-A-2026-7295, BOE núm. 79, de 31-03-2026 (verificado). Su disposición final cuarta, apartado 1, letra b), dice: «Veinticuatro meses después, para el resto de los empresarios y profesionales», contados «desde la entrada en vigor de la orden ministerial prevista en el apartado 1 de la disposición final tercera».
- **Orden HAC/1028/2026, de 2 de octubre** (solución pública de facturación electrónica): BOE-A-2026-20587, BOE núm. 247, de 05-10-2026, **en vigor desde el 06-10-2026** (verificado). De aquí sale el plazo: 06-10-2026 + 24 meses = **6-10-2028**.
- **AEAT, «NOTA INFORMATIVA: Ampliación del plazo de adaptación de los sistemas informáticos de facturación (SIF)»**, página actualizada el 10-12-2026 (verificado): «De acuerdo con la modificación introducida por el Real Decreto-ley 43/2026, de 24 de noviembre … los obligados tributarios deberán tener adaptados sus SIF **antes del 6 de octubre de 2028**.» https://sede.agenciatributaria.gob.es/Sede/iva/sistemas-informaticos-facturacion-verifactu/nota-informativa-ampliacion-plazo-adaptacion-facturacion.html
- RD 1007/2023, texto consolidado en el BOE (verificado): «Última actualización, publicada el 25/11/2026, en vigor a partir del 26/11/2026». En sus referencias posteriores, el último cambio es el del RDL 43/2026.
- **Convalidado, comprobado el 28-12-2026:** resolución de 22-12-2026, publicada el 24-12-2026 ([BOE-A-2026-27040](https://www.boe.es/diario_boe/txt.php?id=BOE-A-2026-27040)). Lo que sigue es lo que se sabía el 14-12-2026.
- **Convalidación:** la página del BOE del RDL 43/2026 **no tiene referencias posteriores** (ni convalidación ni derogación) a 14-12-2026. Un real decreto-ley tiene que convalidarse en los 30 días siguientes a su promulgación (art. 86.2 CE); no calculo la fecha límite exacta. El orden del día de la Diputación Permanente del 26-11-2026 trataba los RDL 37 a 41/2026, no el 43 (leído con WebFetch). Cuatrecasas y elderecho.com lo dan como pendiente de convalidación (**según la búsqueda**). Si el Congreso lo derogara, volverían las fechas del RDL 15/2025.
- Contexto: TeamSystem (07-10-2026, ya en fuentes.md) recogía el anuncio de octubre. Xataka, Fieldfisher y otros hablan de «octubre de 2028» (**según la búsqueda**). La consulta DGT V1042/2026 (13-05-2026) todavía citaba las fechas del 1-1-2027 y del 1-7-2027.

**Estado exacto:** **publicado.** RDL 43/2026 (BOE-A-2026-24701), en vigor desde el 26-11-2026. La nueva fecha única es el 6-10-2028 (24 meses desde el 06-10-2026, la entrada en vigor de la Orden HAC/1028/2026), confirmada por la AEAT. **Pendiente de convalidación** en el Congreso a 14-12-2026.

---

## Lo que no pude comprobar

1. Si el entorno de pruebas acepta como `ObligadoEmision` a una persona física sin alta censal de actividad, y lo exacto que tiene que ser el `NombreRazon`. Solo hay fuentes de terceros.
2. Cómo responde de verdad pruebas con destinatarios inventados (1193 frente a 2001) y si `89890001K` sirve como NIF de pruebas.
3. La interfaz del cliente web del portal de pruebas (da 403 sin certificado).
4. La nueva versión de las FAQ de desarrolladores «actualizado 14-12-2026»: el PDF servido sigue siendo la v1.3. *Resuelto en el punto 4:* la v1.4 se sirve en `sede.agenciatributaria.gob.es` y cambia la numeración (la nº 16 que se cita aquí es la nº 15 de la v1.4).
5. El periodo de validez del certificado de la FNMT, y que el `cacerts` del JDK confíe en USERTrust RSA (no hay JDK instalado).
6. ~~La convalidación del RDL 43/2026.~~ Resuelta el 28-12-2026: está convalidado (ver arriba).
7. La consulta V1042/2026 solo la leí en una reproducción de un tercero, no en la base de datos de la DGT.
8. El hilo de verifactu-php sobre preproducción (la página daba 404) y el hilo de Sage sobre «NIF del certificado» (no lo abrí).

## Descargas (cada una en su carpeta, dentro de `<trabajo>\descargas\`)

`ent-01` índice de la AEAT · `ent-02` descripción de los servicios web v1.0.3 (+ `desc.txt`) · `ent-03` y `ent-04` WSDL de pruebas y de producción · `ent-05` a `ent-10` XSD de pruebas · `ent-11` FAQ v1.3 (+ `faq.txt`) · `ent-12` QR v0.5.0 (+ `qr.txt`) · `ent-13` página de validaciones · `ent-14`, `ent-16` y `ent-21` a `ent-23` portal de pruebas · `ent-15` intento de las FAQ en .gob.es (404) · `ent-17` anuncio del certificado de pruebas · `ent-18` validaciones v1.2.2 (+ `val.txt`) · `ent-19` `errores.properties` · `ent-20` y `ent-51` novedades de la AEAT · `ent-24` y `ent-25` cliente web (403) · `ent-26` respuestas del cotejo QR · `ent-27` DGT V1042/2026 · `ent-28` a `ent-42` páginas de la FNMT · `ent-43` RDL 15/2025 · `ent-44` y `ent-45` RD 1007/2023 · `ent-46` RDL 43/2026 · `ent-47` RD 238/2026 · `ent-48` Orden HAC/1028/2026 · `ent-49` y `ent-50` sede de la AEAT y nota del plazo · `ent-52` CA del entorno de pruebas · `ent-53` Congreso (403).
