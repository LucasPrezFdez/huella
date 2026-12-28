# Archivos de la AEAT

Copias de archivos públicos de la AEAT, descargadas el 14-12-2026 sin certificado. Están aquí para que el M0 no dependa de una descarga y para validar los XML desde el M2. No se modifican: si la AEAT publica una versión nueva, se sustituye el archivo y se anota aquí.

## `esquemas/`

Origen: `https://prewww2.aeat.es/static_files/common/internet/dep/aplicaciones/es/aeat/tikeV1.0/cont/ws/<archivo>` (entorno de pruebas). Los de producción (`www2.agenciatributaria.gob.es`, misma ruta) tienen el mismo contenido, salvo un espacio al final de una línea en `SuministroLR.xsd` y `EventosSIF.xsd`.

| Archivo | Bytes | Last-Modified (pruebas) | Qué es |
|---|---|---|---|
| `SistemaFacturacion.wsdl` | 8.780 | 24-03-2025 | SOAP 1.1 *document/literal*. Operaciones `RegFactuSistemaFacturacion` y `ConsultaFactuSistemaFacturacion` |
| `SuministroLR.xsd` | 1.573 | 17-07-2025 | Raíz del envío: `RegFactuSistemaFacturacion` (cabecera y de 1 a 1000 registros) |
| `SuministroInformacion.xsd` | 49.540 | 09-01-2026 | Tipos comunes: `RegistroAlta`, `RegistroAnulacion`, `SistemaInformatico`, importes, listas |
| `RespuestaSuministro.xsd` | 6.259 | 14-02-2025 | Respuesta: `TiempoEsperaEnvio`, `EstadoEnvio`, `RespuestaLinea`, `RegistroDuplicado` |
| `ConsultaLR.xsd` | 3.886 | 13-10-2025 | Consulta de registros enviados |
| `RespuestaConsultaLR.xsd` | 10.058 | 18-09-2025 | Respuesta de la consulta |
| `EventosSIF.xsd` | 30.873 | 17-07-2025 | Registro de eventos (solo modalidad no VERI\*FACTU) |
| `RespuestaValRegistNoVeriFactu.xsd` | 4.228 | 03-03-2025 | Servicio de validación no VERI\*FACTU (fuera de alcance) |
| `errores.properties` | 25.232 | 30-07-2026 | Catálogo de códigos de error, en **ISO-8859-1**, en tres bloques: rechazo del envío, rechazo del registro y aceptado con errores |

- El `targetNamespace` es `https://www2.agenciatributaria.gob.es/static_files/common/internet/dep/aplicaciones/es/aeat/tike/cont/ws/<Nombre>.xsd`, con `tike/` y **sin** `V1.0`, aunque la URL de descarga lleve `tikeV1.0/`.
- Para validar con firma hará falta también `xmldsig-core-schema.xsd` del W3C, que `SuministroInformacion.xsd` importa.
- El XSD admite la clave de régimen `21` y las exenciones `E7` y `E8`, que no aparecen en el diseño de registro v1.0. La v1 no las usa.

## `ejemplos/`

| Archivo | Origen | Qué es |
|---|---|---|
| `ejemploRegistro.xml` | `AnexosEjemplosFirmaRegFact.zip`, en la página de las especificaciones de la firma v0.1.5 (`https://www.agenciatributaria.es/static_files/AEAT_Desarrolladores/EEDD/IVA/VERI-FACTU/Espec-Tecnicas/AnexosEjemplosFirmaRegFact.zip`) | Un `RegistroAlta` R3 por diferencias, con tres líneas de desglose y huella anterior. Su huella se reproduce en `../huellas.mjs` (caso 4). Ojo: su `CuotaTotal` (41.4) no es la suma de las cuotas (31.4); la diferencia cae justo en la tolerancia de 10 €, así que no sirve como ejemplo de cálculo de totales |

Los NIF `89890001K` y `89890002E` («CERTIFICADO UNO TELEMATICAS» y «CERTIFICADO DOS TELEMATICAS») son los de los ejemplos de la AEAT. No son de ninguna persona.

## Huellas SHA-256 de las copias

```
05919120708ff7650612fa6683c9336eaf919335d9a4db10e86759190af48602  esquemas/SistemaFacturacion.wsdl
cbdac8d427cc5ab5d77ca48974cab0f35d6bb819c4c66db361681e3710aeba36  esquemas/SuministroLR.xsd
ee4c1655175644de44c4c25055ffeb8e5f4bb4bc3834ce8254d4222ef18c8aa1  esquemas/SuministroInformacion.xsd
82acf80f785643caac13087aae66808ed721a13f08ca5218cf8ae81b695549ef  esquemas/RespuestaSuministro.xsd
bf2cdb8fc4b95b291757a72b76d8fffca06a6d30d9329122ca2fd6b2d5f8f1b1  esquemas/ConsultaLR.xsd
de35063acb8d9ba0d6ae51acc6b595de9c2b12333250e95e13108ef5f2670d45  esquemas/RespuestaConsultaLR.xsd
cc7347c6a9a57a0c8edbc6b9ddcce55176452d0db0e68369477e207e9fbdd7e7  esquemas/EventosSIF.xsd
8f47af4f3c49d29b6a62aed261c09f171e855ad6d6bb72ef3fc0b147dc9572f0  esquemas/RespuestaValRegistNoVeriFactu.xsd
06519ceb23422bd6b0ad3bfb659e3007615050da4920781d12cff536481d5902  esquemas/errores.properties
328ff6571e8c75614f0fbe6e6456e472b897c2ed20a86ec42f2667782fdcdc8d  ejemplos/ejemploRegistro.xml
```
