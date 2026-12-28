# M0, punto 2: documentos técnicos y sus versiones

> Anexo del M0, escrito el 14-12-2026. Lo que aquí es «la carpeta de trabajo» o `<trabajo>\…` eran las descargas de ese día, que no se conservan. Lo que hace falta para seguir está en [`m0/`](../../m0/). El resumen y las decisiones están en [`m0-validacion.md`](../m0-validacion.md).

Comprobado el 14-12-2026. Leyenda:

- **[V]** verificado: abrí y leí la fuente.
- **[V-texto]** verificado con el texto sacado por un script propio. Es aproximado: hay palabras partidas y no se ven las tablas.
- **[C]** según las cabeceras HTTP.
- **[I]** inferencia mía.
- **[NC]** no comprobado.

Todas las descargas están en `<trabajo>\descargas\`, una carpeta por descarga. Los scripts están en `<trabajo>\scripts\`: `xlsx2tsv.js`, `xsd-tipos.js` y `pdf-texto.js`.

Limitación: Read con `pages` falla porque falta pdftoppm. Los PDF de validaciones (28 páginas) y de la FAQ (52 páginas) los leí enteros con Read sin `pages`. Los de servicios web, huella y QR solo los leí con `pdf-texto.js`, y solo lo necesario.

---

## 1. Índice de la AEAT

Índice [V]: https://www.agenciatributaria.es/AEAT.desarrolladores/Desarrolladores/_menu_/Documentacion/Sistemas_Informaticos_de_Facturacion_y_Sistemas_VERI_FACTU/Sistemas_Informaticos_de_Facturacion_y_Sistemas_VERI_FACTU.html (HTTP 200; copia en `descargas\indice\indice.html`).

Ruta base de los estáticos: `https://www.agenciatributaria.es/static_files/AEAT_Desarrolladores/EEDD/IVA/VERI-FACTU/`.

| Documento (archivo) | Etiqueta en el índice | Versión interna | Last-Modified [C] | Bytes | En fuentes.md | ¿Cambia? |
|---|---|---|---|---|---|---|
| Descripción de servicios web (`Veri-Factu_Descripcion_SWeb.pdf`) | v1.0.3, 1.673 KB | **1.0.3**, 101 págs. [V-texto, cabecera de cada página] | 14-10-2025 | 1.712.899 | v1.0.3, 28-07-2025 | No cambia la versión. Last-Modified es posterior a la fecha de la versión, y el control de versiones del PDF solo llega a la 1.0.2 [V-texto]. Sin cambio funcional visible. |
| Servicios web en inglés (`..._SWeb_EN.pdf`) | v1.0.3 | [NC] | 14-10-2025 | 1.756.808 | no estaba | Nuevo para nosotros |
| Huella (`Veri-Factu_especificaciones_huella_hash_registros.pdf`) | v0.1.2, 1,11 MB | **0.1.2**, 13 págs. [V-texto] | 08-10-2024 | 1.174.110 | v0.1.2, 27-08-2024 | No |
| QR (`DetalleEspecificacTecnCodigoQRfactura.pdf`) | v0.5.0 («769 MB», errata) | **0.5.0**, 35 págs. [V-texto] | 18-12-2025 | 786.534 | v0.5.0, 10-12-2025 | No. El tablón del 18-12-2025 [V] anuncia la v0.5.0: añade el parámetro opcional «idioma» y revisa los textos de la respuesta del cotejo. |
| FAQ (`FAQs-Desarrolladores.pdf`) | «actualizado 14-12-2026», 780 KB | **v1.3, 4-12-2025** [V, págs. 1-2] | 10-12-2025 | 691.549 | v1.3, 04-12-2025 | **Contradicción.** El índice anuncia una actualización de hoy, pero el servidor da la v1.3: lo descargué dos veces, con no-cache y `?v=`, y el MD5 es el mismo (97c500d4…). El tablón de diciembre de 2026 no tiene ninguna entrada de VERI*FACTU [V]. Puede ser un desfase de publicación; hay que volver a mirarlo en unos días. **Resuelto el mismo día en el punto 4** ([`04-05-multiempresa-y-fiscal.md`](04-05-multiempresa-y-fiscal.md) §0.1): la misma ruta en `sede.agenciatributaria.gob.es` sirve la **v1.4 del 14-12-2026**, que cambia la numeración de las preguntas. |
| Diseño de registro (`DsRegistroVeriFactu.xlsx`) | v1.0, 60 KB | **v1.0, 28-10-2024** [V, hoja de cambios] | 28-10-2024 | 59.877 | sin leer | Ver §2 |
| Validaciones y errores (`Validaciones_Errores_Veri-Factu.pdf`) | v1.2.2, 644 KB | **v1.2.2, 08-04-2026** [V] | 08-04-2026 | 658.946 | sin leer | Ver §3 |
| Firma electrónica (`Espec-Tecnicas/EspecTecGenerFirmaElectRfact.pdf`) | v0.1.5, 1,46 MB | [NC] | 11-03-2025 | 1.497.921 | no estaba | Nuevo para nosotros. La firma no es obligatoria en VERI*FACTU. |
| Anexos de firma (`Espec-Tecnicas/AnexosEjemplosFirmaRegFact.zip`) | 5,74 KB | — | 04-02-2025 | 5.881 | no estaba | Trae ejemplos XML, ver §5 |
| Validación de registros no verificables (`Descripcion_ServicioWeb_ValidacionNoVerifactu.pdf`) | v0.2, 576 KB | [NC] | 22-09-2025 | 589.173 | no estaba | Fuera del alcance de v1 |
| Ejemplos de declaración responsable (`EjemplosDeclaracionResponsable.pdf`) | 708 KB | [NC] | 17-06-2025 | 724.064 | no estaba | Interesa al punto de la declaración responsable |
| WSDL y XSD | subpáginas, «Con certificado» | ver §4 | ver §4 | ver §4 | «piden certificado» | **Se descargan sin certificado** |
| `errores.properties` | subpágina de validaciones, «Con certificado» | — | 30-07-2026 | 25.232 | no estaba | Nuevo; se descarga sin certificado |

Menú del índice: «Tablón de anuncios» y «Portal de Pruebas externas» (https://preportal.aeat.es). No entré en el portal [NC].

**Tablón de anuncios** (https://www.agenciatributaria.es/AEAT.desarrolladores/Desarrolladores/Novedades/<año>/<Mes>/<Mes>.html). Revisé de octubre de 2025 a diciembre de 2026; las copias están en `descargas\novedades-meses\` [V]:

- 19-11-2025: validaciones.
- 10-12-2025: FAQ y validaciones v1.1.8 (clave 20 del IGIC).
- 18-12-2025: validaciones (la de CuotaTotal pasa a excluir las mismas claves que ImporteTotal) y QR v0.5.0.
- El 22-12-2025 hay un aviso sobre «SuministroInformacion.xsd y RespuestaConsultaLR.xsd» (campo HidrocarburosExtraidosDeposito). **Es del SII, no de VERI*FACTU**: el buzón que da es catsii@ y habla de la «versión 1.1». No aplica.
- **01-12-2026: el 10-12-2026 se renovó el certificado TLS de los entornos de pruebas, con nueva CA raíz e intermedia.** Afecta al truststore de Java del cliente SOAP cuando se conecte con prewww1/prewww10.
- En 2026 no hay ninguna otra entrada de VERI*FACTU, y en diciembre tampoco la de la FAQ.

---

## 2. Diseño de registro de facturación

**`DsRegistroVeriFactu.xlsx` v1.0, 28-10-2024** [V]. Hoja «0)Control de cambios»: la v1.0 es la oficial tras la OM HAC/1177/2024 y no cambia nada respecto a la 0.14.4, que añadió RefExterna. Lo convertí a TSV en `<trabajo>\notas\tsv-diseno\`.

Hojas: 1) Remisión (cabecera), 2) Alta, 3) Anulación, 4) Evento, 5) SistemaInformatico, 6) Listas, 7) Leyenda, A) y B) Cuadros de operativa, y Comprobaciones (notas internas de 2023 que no sirven). Leyenda: el texto en rojo o con superíndice «1» indica obligatorio; el fondo de color indica alternativos.

**Cuidado:** el Excel (octubre de 2024) es más antiguo que SuministroInformacion.xsd (Last-Modified 11-01-2026). Cuando no coinciden, manda el XSD (§4.3).

### 2.1 Cabecera (`Cabecera`)

| Campo | Obligatorio | Formato |
|---|---|---|
| ObligadoEmision/NombreRazon | Sí | Alfanumérico(120) |
| ObligadoEmision/NIF | Sí | FormatoNIF(9) |
| Representante (NombreRazon, NIF) | No | igual que el anterior |
| RemisionVoluntaria/FechaFinVeriFactu | No | dd-mm-yyyy. Desde el 01-01-2027 debe ser 31-12 del año actual o del anterior (error 4120). |
| RemisionVoluntaria/Incidencia | No | L4 (S/N) |
| RemisionRequerimiento (RefRequerimiento(18), FinRequerimiento) | No | Solo para sistemas que no son VERI*FACTU; fuera de v1. |
| RegistroFactura | 1-1000 | En cada aparición, o RegistroAlta o RegistroAnulacion (choice). |

### 2.2 RegistroAlta

Obligatorio: «Sí» es obligatorio según el Excel; «Cond.» depende de las validaciones (§3). Los tipos salen del XSD (§4.3).

| Campo | Obligatorio | Formato y longitud | Notas |
|---|---|---|---|
| IDVersion | Sí | L15, «1.0» | |
| IDFactura/IDEmisorFactura | Sí | NIF(9) | Debe coincidir con ObligadoEmision (1108) |
| IDFactura/NumSerieFactura | Sí | Texto de 1 a 60 | ASCII 32-126, sin `" ' < > =` (1130) |
| IDFactura/FechaExpedicionFactura | Sí | dd-mm-yyyy | No puede ser futura (1112) ni anterior al 28-10-2024 (1152) ni a hoy menos 20 años (1133) |
| RefExterna | No | 60 | Texto libre que la AEAT devuelve en la respuesta. Útil para correlacionar. |
| NombreRazonEmisor | Sí | 120 | |
| Subsanacion | No | L4 S/N | Por defecto N |
| RechazoPrevio | No | L17 N/S/X | Por defecto N. X solo con Subsanacion=S (1153). S no se admite sin Subsanacion=S (1161). |
| TipoFactura | Sí | L2: F1, F2, F3, R1-R5 | |
| TipoRectificativa | Cond. | L3: S (sustitución) / I (diferencias) | Obligatorio con R1-R5 (1114); prohibido en las demás (1115) |
| FacturasRectificadas/IDFacturaRectificada | No | 1-1000 × (NIF, NumSerie, Fecha) | Solo con R1-R5 (1117) |
| FacturasSustituidas/IDFacturaSustituida | No | 1-1000 × (NIF, NumSerie, Fecha) | Solo con F3 (1116) |
| ImporteRectificacion (BaseRectificada, CuotaRectificada, CuotaRecargoRectificado) | Cond. | importe 12.2 con signo | Obligatorio con TipoRectificativa=S y prohibido en el resto (1118/1119) |
| FechaOperacion | No | dd-mm-yyyy | Solo si es distinta de la de expedición. Puede ser futura solo con las claves 14/15. |
| DescripcionOperacion | Sí | 500 | |
| FacturaSimplificadaArt7273 | No | S/N | S solo con F1, F3 o R1-R4 |
| FacturaSinIdentifDestinatarioArt61d | No | S/N | S solo con F2 o R5 |
| Macrodato | Cond. | S/N | Obligatorio si \|ImporteTotal\| ≥ 100.000.000 |
| EmitidaPorTerceroODestinatario / Tercero | No | D/T | Fuera de v1 |
| Destinatarios/IDDestinatario | Cond. | 1-1000 × (NombreRazon(120) + NIF(9) **o** IDOtro{CodigoPais, IDType L7, ID(20)}) | Obligatorio con F1, F3 y R1-R4 (1189); prohibido con F2 y R5 (1190) |
| Cupon | No | S/N | S solo con R1 o R5 |
| Desglose/DetalleDesglose | Sí | 1-12 | Ver la tabla siguiente |
| CuotaTotal | Sí | importe 12.2 con signo | = Σ(CuotaRepercutida + CuotaRecargoEquivalencia) ± 10 € (aviso 2006) |
| ImporteTotal | Sí | importe 12.2 con signo | = Σ(Base + Cuota + Recargo) ± 10 € (aviso 2005). **Sin IRPF ni suplidos** (FAQ nº 20). |
| Encadenamiento | Sí | choice: PrimerRegistro = «S» **o** RegistroAnterior{IDEmisorFactura, NumSerieFactura(60), FechaExpedicionFactura, Huella(64)} | |
| SistemaInformatico | Sí | ver §2.4 | |
| FechaHoraHusoGenRegistro | Sí | `xs:dateTime`; el Excel exige `YYYY-MM-DDThh:mm:ss±hh:mm` | Mandar siempre el desfase horario (1244, 2004) |
| NumRegistroAcuerdoFacturacion (15), IdAcuerdoSistemaInformatico (16) | No | | Fuera de v1 |
| TipoHuella | Sí | L12: «01» (SHA-256) | |
| Huella | Sí | hasta 64 caracteres | 64 hexadecimales en mayúscula |
| ds:Signature | No | XAdES | No es obligatoria en VERI*FACTU |

**DetalleDesglose** (de 1 a 12 líneas):

| Campo | Obligatorio | Formato | Notas para el régimen general del IVA |
|---|---|---|---|
| Impuesto | No | L1: 01 IVA, 02 IPSI, 03 IGIC, 05 Otros | Si se omite se toma IVA. Mandar siempre 01. |
| ClaveRegimen | Cond. | L8A, 2 posiciones | Obligatoria con IVA (1245). En v1, sobre todo la 01. |
| CalificacionOperacion | choice | L9: S1, S2, N1, N2 | Excluyente con OperacionExenta (1196); debe venir uno de los dos (1195) |
| OperacionExenta | choice | L10: E1-E6 | Con la clave 01 no se admiten E2 ni E3 (1199). Si hay exención no se informan tipo, cuota ni recargo (1238). |
| TipoImpositivo | Cond. | `\d{1,3}(\.\d{0,2})?` | Obligatorio con S1 (1208). Valores IVA: 0, 2, 4, 5, 7.5, 10 y 21, con ventanas de fechas para el 2, el 5 y el 7,5 (1124, 1235, 1236). |
| BaseImponibleOimporteNoSujeto | Sí | importe 12.2 con signo | |
| BaseImponibleACoste | No | | Solo con la clave 06 (1257) |
| CuotaRepercutida | Cond. | importe 12.2 con signo | Solo con S1 (1207). Con S2 vale 0 (1198). Con N1/N2 no se informa (1237). |
| TipoRecargoEquivalencia / CuotaRecargoEquivalencia | No | | Fuera de v1 (recargo de equivalencia excluido) |

### 2.3 RegistroAnulacion

| Campo | Obligatorio | Formato | Notas |
|---|---|---|---|
| IDVersion | Sí | «1.0» | |
| IDFactura/IDEmisorFacturaAnulada | Sí | NIF(9) | Debe coincidir con ObligadoEmision |
| IDFactura/NumSerieFacturaAnulada | Sí | 1-60 | |
| IDFactura/FechaExpedicionFacturaAnulada | Sí | dd-mm-yyyy | |
| RefExterna | No | 60 | |
| SinRegistroPrevio | No | S/N | S cuando la AEAT no tiene el alta (cuadro de operativa 9/10) |
| RechazoPrevio | No | **S/N** | Aquí la lista es S/N, no N/S/X |
| GeneradoPor / Generador | No | E/D/T + persona | Si va uno, va el otro (1224). Con E, NIF obligatorio (1227). |
| Encadenamiento, SistemaInformatico, FechaHoraHusoGenRegistro, TipoHuella, Huella | Sí | igual que en el alta | La anulación también forma parte de la cadena |
| ds:Signature | No | | |

### 2.4 SistemaInformatico (en el alta y en la anulación)

En el XSD **todos son obligatorios** [V]:

- NombreRazon (120) y, a elegir, NIF(9) o IDOtro. No se admite IDType 07 (1221).
- NombreSistemaInformatico (30).
- IdSistemaInformatico (2): letras mayúsculas sin Ñ o dígitos.
- Version (50).
- NumeroInstalacion (100).
- TipoUsoPosibleSoloVerifactu, TipoUsoPosibleMultiOT e IndicadorMultiplesOT, los tres S/N.

FAQ v1.3 nº 4 [V]: el SIF se identifica por NIF del productor + IdSistemaInformatico + NumeroInstalacion. En un SaaS multiempresa, cada obligado es un «SIF virtual» con su propio NumeroInstalacion, e IndicadorMultiplesOT se calcula por obligado. Error 1242: «No existe el sistema informático».

### 2.5 Listas que importan para v1 [V, hoja «6)Listas»]

- **L1 Impuesto:** 01 IVA (v1 solo usa esta), 02 IPSI, 03 IGIC, 05 Otros.
- **L2 TipoFactura:**
  - F1: factura completa (arts. 6, 7.2 y 7.3 del RD 1619/2012).
  - F2: simplificada, o sin identificar al destinatario según el art. 6.1.d).
  - F3: emitida en sustitución de simplificadas.
  - R1: error fundado en derecho y art. 80 Uno, Dos y Seis.
  - R2: art. 80.3 (concurso).
  - R3: art. 80.4 (créditos incobrables).
  - R4: resto.
  - R5: rectificativa de simplificadas.
  - En v1 lo previsible es F1, F2, R1/R4 y R5.
- **L3 TipoRectificativa:** S (sustitución) e I (diferencias).
- **L4/L5:** S/N.
- **L7 IDType:** 02 NIF-IVA, 03 pasaporte, 04 documento oficial del país de residencia, 05 certificado de residencia, 06 otro, 07 no censado.
- **L8A ClaveRegimen (IVA):** 01 general, 02 exportación, 03 bienes usados/arte (REBU), 04 oro de inversión, 05 agencias de viajes, 06 grupo de entidades, 07 criterio de caja, 08 IPSI/IGIC, 09 agencias como mediadoras, 10 cobros por cuenta de terceros, 11 arrendamiento de local, 14 IVA pendiente en certificaciones de obra pública, 15 tracto sucesivo pendiente, 17 OSS/IOSS, 18 recargo de equivalencia, 19 REAGYP, 20 régimen simplificado.
  - **En el XSD también existe la clave 21, que no está en el Excel ni se documenta** (§4.3).
  - Comprobado [V] con `tsv-diseno\07_6_Listas.tsv`, filas 57-76. La 01 es «Operación de régimen general» y la 06 es «Régimen especial grupo de entidades en IVA (Nivel Avanzado)».
- **L9 CalificacionOperacion:**
  - S1: sujeta y no exenta, sin inversión del sujeto pasivo.
  - S2: sujeta y no exenta, con inversión.
  - N1: no sujeta por los arts. 7, 14 y otros.
  - N2: no sujeta por reglas de localización.
- **L10 OperacionExenta** [V, filas 106-114]: E1 (art. 20), E2 (art. 21), E3 (art. 22), E4 (arts. 23 y 24), E5 (art. 25) y E6 (otros). **El XSD añade E7 y E8, sin documentar.**
- **L12 TipoHuella:** 01 SHA-256.
- **L15 IDVersion:** 1.0.
- **L16 GeneradoPor:** E/D/T.
- **L17 RechazoPrevio (alta):** N, S y X. X significa que el registro no existe en la AEAT, haya habido rechazo o no.

---

## 3. Validaciones y errores

**`Validaciones_Errores_Veri-Factu.pdf` v1.2.2, 08-04-2026, 28 págs.** [V]: https://www.agenciatributaria.es/static_files/AEAT_Desarrolladores/EEDD/IVA/VERI-FACTU/Validaciones_Errores_Veri-Factu.pdf

**Cambios desde la v1.0.2** [V, control de versiones, págs. 3-5]:

| Versión | Fecha | Cambio |
|---|---|---|
| 1.0.2 | 24-02-2025 | CuotaRepercutida ±10 €, sea cual sea la base |
| 1.0.3 | 18-03-2025 | Nuevo «aceptado con errores» por mal uso de PrimerRegistro; se quita la validación de NIF emisor = destinatario |
| 1.0.5 | 16-04-2025 | ImporteTotal también excluye la clave 08 |
| 1.1.3 / 1.1.4 | 09-2025 | La validación de caracteres prohibidos solo se mantiene en NumSerieFactura |
| 1.1.7 | 19-11-2025 | Nueva sección 5, Aclaraciones |
| 1.1.8 | 10-12-2025 | Clave 20 del IGIC |
| 1.1.9 | 12-12-2025 | CuotaTotal excluye las mismas claves que ImporteTotal |
| 1.2.0 | 14-01-2026 | Cambia FechaFinVeriFactu |
| 1.2.1 | 23-02-2026 | «Holanda» pasa a «Países Bajos» |
| 1.2.2 | 08-04-2026 | Erratas en las leyes del IGIC (§5.2.2) |

### 3.1 Rechazo frente a aceptado con errores (§3.1 p. 6; §4 pp. 20-23) [V]

- **Errores estructurales** (XSD, parseo, codificación) o **de cabecera**: rechazan el envío completo con un SoapFault o con EstadoEnvio=Incorrecto (códigos 4xxx).
- **Errores sintácticos o de negocio en un registro**: rechazan solo ese registro, que queda «Incorrecto» y **no se guarda**. El resto del envío sigue procesándose.
- **Errores admisibles** (códigos 2xxx): el registro **se guarda** como «AceptadoConErrores» y **hay que subsanarlo** (§4.3.1):
  - 2000: huella mal calculada.
  - 2001: destinatario no censado.
  - 2005/2006: ImporteTotal o CuotaTotal fuera de margen.
  - 2007: PrimerRegistro=S cuando ya hay registros.
- Admisibles que **no** hace falta subsanar: 2004 (FechaHoraHusoGenRegistro fuera de margen) y 2009 (IPSI sin clave; pasa a rechazo el 01-01-2027).
- EstadoEnvio = Correcto / ParcialmenteCorrecto / Incorrecto. EstadoRegistro = Correcto / AceptadoConErrores / Incorrecto [V, XSD].
- La **subsanación** es un nuevo RegistroAlta con el mismo IDFactura y Subsanacion=S. Va en la cadena como un registro más. No sirve cuando el caso exige una rectificativa (FAQ nº 17).

Consecuencia para el diseño [I]:

- Un registro rechazado **no** existe en la AEAT. Hay que corregirlo y reenviarlo:
  - Si nunca se aceptó, como alta con Subsanacion=S y RechazoPrevio=X, o como alta normal.
  - Si ya existía, con Subsanacion=S y RechazoPrevio=S. Ver la tabla de operativa en §3.3.
- Un registro «AceptadoConErrores» ya existe y hay que mandar una subsanación.
- Los dos casos necesitan sus propios estados en el modelo.

### 3.2 Validaciones que condicionan el diseño [V, §3.1.3]

- **Duplicados:** el registro se identifica por IDEmisorFactura + NumSerieFactura + FechaExpedicionFactura (FAQ nº 6).
  - Un alta normal sobre un IDFactura que ya existe da **3000 «Registro de facturación duplicado»**. Viene con el bloque `RegistroDuplicado` {IdPeticionRegistroDuplicado, EstadoRegistroDuplicado ∈ {Correcta, AceptadaConErrores, Anulada}, CodigoErrorRegistro, DescripcionErrorRegistro}.
  - **Los literales del estado del duplicado están en femenino y son distintos de los de EstadoRegistro.**
  - Relacionados:
    - 3001: ya dado de baja.
    - 3002: no existe (al anular).
    - 3003: el presentador no tiene permisos.
    - 3004: alta hecha por formulario.
  - Un 3000 tras un reintento por timeout puede significar «ya lo tenían» [I]. Sirve para la idempotencia: si EstadoRegistroDuplicado es Correcta, se da por enviado.
- **Encadenamiento:** la AEAT **no rechaza** una cadena rota; solo avisa.
  - 2000: huella incorrecta.
  - 2002/2003: huella anterior con longitud o contenido mal.
  - 2007: PrimerRegistro indebido.
  - 2008: huella anterior igual a la actual.
  - Sí rechaza un bloque mal formado: 1174, 1175, 1180, 1269, 1291 y 1292.
  - El control de la cadena es responsabilidad del SIF (FAQ nº 15, 7.i).
- **Fechas:**
  - Expedición: no futura (1112), no anterior al 28-10-2024 (1152) ni a hoy menos 20 años (1133).
  - FechaOperacion: no puede pasar del año siguiente (1125) ni ser anterior a hoy menos 20 años (1134). Si es futura, solo con las claves 14/15 (1146/1147/1149/1173).
  - FechaHoraHusoGenRegistro: con desfase horario (1244, 1268) y no posterior a la hora de la AEAT. Si lo es, aviso 2004; el margen lo rellena el servidor en el texto del mensaje y el PDF no lo cuantifica.
- **NIF:**
  - El emisor debe ser ObligadoEmision (1108).
  - NIF no censado: 4104/4107 en la cabecera (rechazo del envío) y 1109/1110 en el registro.
  - Formato: 4109/4116 y 1123.
  - El NIF del destinatario debe estar censado y ser distinto del emisor (1193). Si es correcto pero no está censado, aviso 2001.
  - Con NIF de persona física hay que informar NombreRazon (1282/1283).
  - En IDOtro con CodigoPais ES solo valen 03 o 07 (1232-1234).
  - Con IDType 02 se valida el NIF-IVA por país (pág. 18; 1254/1255 para XI y GB).
  - El certificado debe ser del obligado, de un colaborador social, de un apoderado o de un sucesor (4112).
- **Tolerancias entre el desglose y los totales:**
  - Por línea S1: CuotaRepercutida = Base × Tipo / 100 ± 10,00 €. Si no cuadra, **rechazo 1142**. Base y cuota deben tener el mismo signo (rechazo 1143). No se aplica con TipoRectificativa=I ni con R2/R3 (§15.7).
  - CuotaTotal = Σ(repercutida + recargo) ± 10 € (**aviso 2006**, §16). ImporteTotal = Σ(base + repercutida + recargo) ± 10 € (**aviso 2005**, §17). Ninguno de los dos se aplica con las claves 03, 05, 06, 08 y 09.
  - Ambigüedad: errores.properties también tiene 1210 y 1216, con el mismo texto que 2005/2006 pero en la lista de rechazos. El PDF solo describe el aviso [NC: no sé cuándo salta 1210/1216].
  - F2: Σ(base + cuota) ≤ 3.000 € (+10), salvo que haya acuerdo de facturación o Art61d=S (rechazo 1150).
- **Cuadro de operativa del alta** (§6, págs. 26-28):

  | Caso | No existe | Existe alta | Existe anulación |
  |---|---|---|---|
  | Alta normal | OK | ERROR 3000 | ERROR 3000 |
  | Alta tras rechazo (Subsanacion=S, RechazoPrevio=X) | OK | ERROR | ERROR |
  | Subsanación (S, N) | ERROR | OK | OK (reactiva el registro) |
  | Subsanación de un rechazo (S, S) | ERROR | OK | OK |

- **Cuadro de operativa de la anulación:**

  | Caso | No existe | Existe alta | Existe anulación |
  |---|---|---|---|
  | Anulación normal | ERROR 3002 | OK | OK |
  | SinRegistroPrevio=S | OK | ERROR | ERROR |

- **Inconsistencias con la FAQ v1.3:**
  - La nº 20 dice que la validación de ImporteTotal excluye «03, 05, 06 y 09»; §17 añade la 08.
  - La nº 26 dice que con IPSI no se informa la clave; §15.6 la exige (aviso hasta el 31-12-2026 y rechazo desde el 01-01-2027).
  - Manda el documento de validaciones, que es más reciente.

### 3.3 Códigos de error que la aplicación tiene que tratar

Fuente: `errores.properties` [V], https://prewww2.aeat.es/static_files/common/internet/dep/aplicaciones/es/aeat/tikeV1.0/cont/ws/errores.properties (ISO-8859-1, 25.232 bytes, Last-Modified 30-07-2026; copia en `descargas\xsd\pruebas-prewww2\errores.properties`).

Tiene tres categorías:

- Líneas 1-46: «rechazo del envío completo».
- Líneas 47-242: «rechazo de la factura (o de la petición completa si el error se produce en la cabecera)».
- Líneas 243 y siguientes: «aceptación del registro… (posteriormente deben ser subsanados)».

**Propuesta [I]:** cargar el archivo entero como tabla (código → texto, categoría) en el simulador y en el cliente, y tratar a mano solo los códigos de esta tabla.

| Código | Categoría | Texto resumido | Qué hace la aplicación [I] |
|---|---|---|---|
| 4102, 4103, 4113, 4114, 4119, 4138 | Envío rechazado | XML fuera del esquema, no parseable, más de 1000 registros, no es UTF-8, petición vacía | Error de programación. Alerta; no reintentar. |
| 4104, 4107, 4109, 4115, 4116 | Envío rechazado | NIF de ObligadoEmision no identificado o con formato incorrecto | Bloquear la empresa; revisar sus datos |
| 4112 | Envío rechazado | El titular del certificado no es obligado, colaborador, apoderado ni sucesor | Revisar el certificado o el apoderamiento |
| 4120 | Envío rechazado | FechaFinVeriFactu incorrecta | Solo si se usa la renuncia |
| 4108, 4110, 4111, 4128, 3500, 3501 | Envío rechazado | Errores técnicos de la AEAT | Reintentar más tarde |
| 4134, 4139, 4141 | Envío rechazado | Servicio no activo, no habilitado en producción, acceso suspendido | Parar la cola; reintentar más tarde |
| 1100-1107 | Registro rechazado | Valor incorrecto (genérico, CodigoPais, IDType, ID, NumSerie, Fecha, TipoFactura, TipoRectificativa) | Corregir y reenviar |
| 1108 | Registro rechazado | IDEmisorFactura ≠ ObligadoEmision | Error de programación |
| 1109, 1110, 1123, 1193, 1282, 1283 | Registro rechazado | NIF no censado o mal formado; destinatario = emisor; falta el nombre de la persona física | Pedir al usuario que corrija el cliente |
| 1112, 1125, 1133, 1134, 1152 | Registro rechazado | Fechas fuera de rango | Validar en local antes de emitir |
| 1114-1119 | Registro rechazado | Coherencia de rectificativas y sustitutivas | Validar en local |
| 1124, 1235, 1236 | Registro rechazado | TipoImpositivo no admitido o fuera de su ventana de fechas | Validar en local |
| 1130, 1287 | Registro rechazado | Caracteres prohibidos | Validar la serie en local |
| 1142, 1143 | Registro rechazado | Cuota fuera de ±10 € o de distinto signo que la base | Validar en local |
| 1150 | Registro rechazado | F2 por encima de 3.000 € | Validar en local; obliga a emitir F1 |
| 1153, 1161, 1171, 1275, 1276 | Registro rechazado | Combinación Subsanacion/RechazoPrevio/SinRegistroPrevio no válida | Error de programación |
| 1174, 1175, 1180, 1269, 1291, 1292, 1262, 1264 | Registro rechazado | Bloque de encadenamiento o huella mal formados | Error de programación |
| 1176, 1177, 1179, 1220-1223, 1226, 1212, 1213, 1242 | Registro rechazado | SistemaInformatico incorrecto o inexistente | Configuración |
| 1189, 1190 | Registro rechazado | Destinatarios obligatorios o prohibidos según TipoFactura | Validar en local |
| 1195-1209, 1237, 1238, 1245, 1246, 1252, 1286 | Registro rechazado | Coherencia de clave, calificación, exención, tipo y cuota | Validar en local |
| 1244, 1268 | Registro rechazado | FechaHoraHusoGenRegistro con formato o longitud incorrectos | Error de programación |
| 1210, 1216 | Registro rechazado (?) | ImporteTotal o CuotaTotal incorrectos | Ver la ambigüedad de §3.2 |
| **3000** | Registro rechazado | **Duplicado**; viene con el bloque RegistroDuplicado | Si EstadoRegistroDuplicado es Correcta o AceptadaConErrores, marcar como enviado (idempotencia) |
| 3001 | Registro rechazado | Ya dado de baja | Conciliar el estado |
| 3002 | Registro rechazado | No existe (al anular) | Reenviar con SinRegistroPrevio=S |
| 3003, 3004 | Registro rechazado | Sin permisos; alta hecha por formulario | Intervención manual |
| **2000** | Aceptado con errores | Huella mal calculada | Subsanar y revisar el cálculo |
| **2001** | Aceptado con errores | NIF del destinatario no censado | Subsanar o avisar al usuario |
| 2002, 2003, 2008 | Aceptado con errores | Huella anterior incorrecta o igual a la actual | Error de programación; subsanar |
| 2004 | Aceptado con errores | FechaHoraHusoGenRegistro fuera de margen | Revisar el reloj (NTP); no hace falta subsanar |
| **2005, 2006** | Aceptado con errores | ImporteTotal o CuotaTotal fuera de ±10 € | Subsanar |
| **2007** | Aceptado con errores | PrimerRegistro=S con registros previos | Subsanar; error en la cadena |
| 2009 | Aceptado con errores | IPSI sin ClaveRegimen | No aplica en v1 |

---

## 4. WSDL y XSD

### 4.1 Pruebas de descarga [V, curl.exe sin certificado de cliente, 14-12-2026]

Ruta: `/static_files/common/internet/dep/aplicaciones/es/aeat/tikeV1.0/cont/ws/<archivo>`.

| Host | Resultado |
|---|---|
| `https://prewww2.aeat.es` (el que enlaza la página) | **200 en todos**, sin certificado |
| `https://www2.agenciatributaria.gob.es` (producción) | **200 en todos**, sin certificado |
| `https://sede.agenciatributaria.gob.es` | 200, mismos bytes que www2 |
| `https://www1.agenciatributaria.gob.es` | 302 a `/Sede/errores/erro4033.html` (403, «No se detecta certificado electrónico») |
| `https://www.agenciatributaria.es` | 404 |

Conclusión: **fuentes.md está mal en esto.** El WSDL y los XSD son archivos estáticos públicos. El icono «Con certificado» de la página de la AEAT confunde.

En cambio, el **endpoint SOAP de pruebas** `https://prewww1.aeat.es/wlpl/TIKE-CONT/ws/SistemaFacturacion/VerifactuSOAP` **sí exige certificado**: el TLS se completa, pero un GET sin certificado da 302 a erro4033 («403 Error de identificación…»). No probé un POST [NC].

Copias:

- `descargas\xsd\pruebas-prewww2\`
- `descargas\xsd\produccion-www2\`
- Primeros intentos: `descargas\xsd-intento\`

| Archivo | Bytes (pruebas / producción) | Last-Modified pruebas | Last-Modified producción | Atributo `version` del schema |
|---|---|---|---|---|
| SistemaFacturacion.wsdl | 8.780 | 24-03-2025 | 01-10-2025 | — |
| SuministroLR.xsd | 1.573 / 1.574 | 17-07-2025 | 01-10-2025 | 1.0 |
| SuministroInformacion.xsd | 49.540 | 09-01-2026 | 11-01-2026 | 1.0 |
| RespuestaSuministro.xsd | 6.259 | 14-02-2025 | 01-10-2025 | 1.0 |
| ConsultaLR.xsd | 3.886 | 13-10-2025 | 13-10-2025 | 1.0 |
| RespuestaConsultaLR.xsd | 10.058 | 18-09-2025 | 01-10-2025 | 1.0 |
| EventosSIF.xsd | 30.873 / 30.874 | 17-07-2025 | 01-10-2025 | 1.0 |
| RespuestaValRegistNoVeriFactu.xsd | 4.228 | 03-03-2025 | 01-10-2025 | — [NC] |
| errores.properties | 25.232 | 30-07-2026 | 30-07-2026 | — |

Entre pruebas y producción el contenido es idéntico salvo un espacio al final de una línea (SuministroLR l.19 y EventosSIF l.7) [V, diff].

### 4.2 Namespaces y WSDL [V]

- targetNamespace: `https://www2.agenciatributaria.gob.es/static_files/common/internet/dep/aplicaciones/es/aeat/tike/cont/ws/<Nombre>.xsd`.
  - Ojo: la ruta es `tike/`, **sin** `V1.0`, aunque las URL de descarga lleven `tikeV1.0/`.
  - El namespace del WSDL acaba en `SistemaFacturacion.wsdl`.
  - SuministroLR importa SuministroInformacion con `schemaLocation` relativo.
- Raíz del envío: `RegFactuSistemaFacturacion` {Cabecera, RegistroFactura (1-1000) = choice(sf:RegistroAlta | sf:RegistroAnulacion)}.
- WSDL: SOAP 1.1 document/literal, `soapAction=""`.
  - PortType `sfPortTypeVerifactu` con las operaciones `RegFactuSistemaFacturacion` y `ConsultaFactuSistemaFacturacion`.
  - `sfPortTypePorRequerimiento` solo tiene RegFactu.
- Endpoints de pruebas:
  - `https://prewww1.aeat.es/wlpl/TIKE-CONT/ws/SistemaFacturacion/VerifactuSOAP`.
  - Con certificado de sello: `https://prewww10.aeat.es/wlpl/TIKE-CONT/ws/SistemaFacturacion/VerifactuSOAP`.
  - Producción usa www1/www10.agenciatributaria.gob.es; fuera del alcance.
- Respuesta (RespuestaSuministro.xsd):
  - CSV (opcional).
  - DatosPresentacion (NIFPresentador, TimestampPresentacion, IdPeticion).
  - Cabecera.
  - **TiempoEsperaEnvio** (`\d{0,4}` segundos).
  - EstadoEnvio.
  - RespuestaLinea (0-1000) {IDFactura, Operacion (Alta/Anulacion), RefExterna, EstadoRegistro, CodigoErrorRegistro, DescripcionErrorRegistro (1500), RegistroDuplicado}.
- Control de flujo (SWeb, pág. 38) [V-texto]: hay que esperar TiempoEsperaEnvio segundos antes del siguiente envío, o hasta tener acumulados 1000 registros, lo que ocurra primero.

### 4.3 Tipos del XSD que afectan al código [V, `scripts\xsd-tipos.js` sobre SuministroInformacion.xsd]

- **Importes:** `ImporteSgn12.2Type` = `(\+|-)?\d{1,12}(\.\d{0,2})?`. Es un texto con punto decimal, hasta 12 enteros y 2 decimales. El ejemplo oficial usa `0.4` y `41.4`, sin ceros a la derecha.
  - Para la huella hay que serializar el importe **exactamente igual** que en el XML.
- **Tipo impositivo:** `Tipo2.2Type` = `\d{1,3}(\.\d{0,2})?`.
- **NIF:** `NIFType` con length=9.
- **Fecha:** `fecha` = `dd-mm-yyyy`.
- **NumSerieFactura:** `TextoIDFacturaType` de 1 a 60. En RegistroAnterior es `TextMax60Type`.
- **Huella:** `TextMax64Type`; la longitud la valida la AEAT (1262, 2002).
- **FechaHoraHusoGenRegistro:** `xs:dateTime`. El XSD admite valores sin zona, pero la AEAT exige el desfase horario.
- **Opcionalidad:** DetalleDesglose tiene maxOccurs=12; Impuesto y ClaveRegimen tienen minOccurs=0; en SistemaInformatico todos los campos son obligatorios, incluido IndicadorMultiplesOT.
- **Diferencias con el Excel v1.0:** la clave de régimen `21` y las exenciones `E7` y `E8` están en el XSD sin documentación. No usarlas en v1; preguntar o vigilar el tablón [NC: no sé qué son].

---

## 5. Ejemplos XML publicados por la AEAT

1. **`AnexosEjemplosFirmaRegFact.zip`** [V]: https://www.agenciatributaria.es/static_files/AEAT_Desarrolladores/EEDD/IVA/VERI-FACTU/Espec-Tecnicas/AnexosEjemplosFirmaRegFact.zip (5.881 bytes; HTTP 200). Copia en `descargas\ejemplos-firma\` y descomprimido en `descargas\ejemplos-firma\x\`.
   - `ejemploRegistro.xml` (3.756 bytes, 03-02-2025): un RegistroAlta suelto, sin sobre SOAP.
     - R3 por diferencias, con 3 líneas de desglose (claves 01 y 05; tipos 4, 21 y 10) y RegistroAnterior.
     - Usa los NIF de prueba de la AEAT 89890001K (emisor) y 89890002E (destinatario). Interesa al punto 1.
     - **Recalculé la huella** con la fórmula de la especificación (`IDEmisorFactura=…&NumSerieFactura=…&FechaExpedicionFactura=…&TipoFactura=…&CuotaTotal=41.4&ImporteTotal=241.4&Huella=<anterior>&FechaHoraHusoGenRegistro=2025-02-03T14:30:00+01:00`, SHA-256 en hexadecimal mayúscula) y **sale la misma que en el ejemplo** (FF954378…C105AA). **Es un vector de prueba oficial para el test unitario de la huella** [V].
     - Pega: CuotaTotal es 41.4, cuando la suma de cuotas da 31.4; justo 10 € de diferencia, dentro de la tolerancia y con una clave 05 de por medio. **No vale como ejemplo de cálculo de totales.**
   - `ejemploRegistro-firmado-epes-xades4j.xml` (11.342 bytes): el mismo registro firmado con XAdES-EPES usando xades4j. No lo leí [NC]. Solo hace falta si algún día se firma.
2. **Descripción de servicios web v1.0.3, anexos II-IV (págs. 52-101)** [V-texto, índice del PDF]. Ejemplos de **petición** SOAP:
   - Alta (9.1).
   - Subsanación (9.1.2.1, pág. 57).
   - Alta tras rechazo (9.1.3, pág. 60).
   - Anulación (9.2.1.1, pág. 65).
   - Anulación tras rechazo (9.2.2.1, pág. 68).
   - Anulación sin registro previo (9.2.3.1, pág. 72).
   - Envío agrupado con 2 altas y 1 anulación (9.3.1, pág. 74).
   - Consulta del emisor y del destinatario, con **su XML de respuesta** (11.1, págs. 93-100).
   - **SoapFault de ejemplo** (pág. 28).

   Lo que **no** encontré es un ejemplo XML de la respuesta a RegFactuSistemaFacturacion (EstadoEnvio y RespuestaLinea). Solo está la tabla de campos (págs. 35-43). La extracción de texto no es fiable con las tablas, así que hay que confirmarlo abriendo esas páginas [NC]. Para el simulador, la respuesta se puede construir a partir de RespuestaSuministro.xsd.
3. QR v0.5.0, §9: ejemplos de respuestas del servicio de cotejo del QR. No son del servicio SOAP.

---

## 6. Qué cambia en fuentes.md y m0-validacion.md (propuesta; no he tocado la carpeta huella)

- El WSDL y los XSD **no** piden certificado. El que lo pide es el endpoint SOAP.
- Añadir:
  - Diseño de registro v1.0 (28-10-2024).
  - Validaciones v1.2.2 (08-04-2026).
  - `errores.properties` (30-07-2026).
  - Firma v0.1.5 con su zip de ejemplos.
  - SWeb en inglés.
  - Servicio de validación no VERI*FACTU v0.2.
  - Ejemplos de declaración responsable.
  - RespuestaValRegistNoVeriFactu.xsd.
- FAQ: la servida sigue siendo la v1.3, pero el índice anuncia «actualizado 14-12-2026». Volver a comprobarlo.
- Aviso del 10-12-2026: cambia la CA del certificado TLS del entorno de pruebas.

## 7. Lo que no pude comprobar

- La FAQ supuestamente actualizada el 14-12-2026: el servidor da la v1.3.
- Versión interna de la firma v0.1.5, del servicio no VERI*FACTU v0.2 y de la SWeb en inglés. Solo vi la etiqueta del índice.
- Por qué Last-Modified de la SWeb es el 14-10-2025 si su versión es del 28-07-2025.
- Qué son la clave 21 y las exenciones E7/E8 del XSD.
- Cuándo salta 1210/1216 (rechazo) en lugar de 2005/2006 (aviso).
- El margen exacto del aviso 2004.
- Si existe un ejemplo XML de la respuesta a RegFactu.
- El comportamiento del endpoint SOAP ante un POST sin certificado. Solo probé un GET.
- El contenido de preportal.aeat.es.
- Read con `pages` no funciona aquí (falta pdftoppm): la SWeb, la huella y el QR solo los leí con texto extraído, sin ver las tablas.
