# ADR-013 · Una cadena por empresa, con un número de instalación aleatorio y los indicadores calculados por el sistema

- **Estado:** propuesta. Se acepta al fusionar el PR que la implementa
- **Fecha:** 28-12-2026, al empezar el M2
- **Deciden:** el usuario y el asistente

## Contexto y problema

La orden HAC/1177/2024 pide «cadenas independientes […] para cada obligado tributario» (art. 2.b) y «una única cadena» por obligado y sistema (art. 7.c). El anexo [`m0/04-05`](../m0/04-05-multiempresa-y-fiscal.md) §A recoge las fuentes. Faltaba fijar cómo se guarda la cadena, el número de instalación, los indicadores del bloque `SistemaInformatico`, qué pasa si el reloj va hacia atrás y qué hacer al reiniciar la demo.

## Factores de la decisión

- Que ninguna empresa espere a otra (ADR-005).
- Que los datos del bloque `SistemaInformatico` los ponga el sistema y no la persona usuaria.
- No afirmar nada que la 1.0.0 no haga.

## Opciones consideradas

- **Cadena:** una por empresa, una por serie o una para toda la instalación.
- **Número de instalación:** un UUID aleatorio, una fecha con un contador o un número escrito en la configuración.
- **`TipoUsoPosibleSoloVerifactu`:** «S» o «N».
- **Reloj hacia atrás:** rechazar la emisión, o emitir y dejar constancia.

## Decisión

- **Una cadena por empresa.** Todas sus series y sus anulaciones van en ella, en el orden en que se generan. Una cadena por serie incumple el art. 7.c, y una sola para todas mezclaría empresas y las haría esperarse.
- **La posición** empieza en 1 y no tiene huecos. El primer registro lleva `PrimerRegistro = S` y los demás, los datos del anterior.
- **Número de instalación:** un UUID aleatorio por empresa. Se crea al darla de alta y no cambia.
- **`IndicadorMultiplesOT`:** se calcula en la transacción que genera el registro. Es «S» si la instalación tiene más de una empresa.
- **`TipoUsoPosibleMultiOT`:** «S», porque huella es multiempresa.
- **`TipoUsoPosibleSoloVerifactu`:** «S». huella solo se diseña para la modalidad VERI\*FACTU: no firma los registros ni lleva registro de eventos, que es lo que exigiría «N». **Esto describe el diseño, no un cumplimiento:** la 1.0.0 no envía los registros, así que no cumple el reglamento en ninguna modalidad (ADR-012).
- **Fecha y hora de generación:** se leen con la cadena ya bloqueada, en hora peninsular y con segundos.
- **Reloj hacia atrás:** si la hora es más de un minuto anterior a la del registro previo, se emite igual y queda un evento de auditoría. Es la recomendación del M0 a partir de la FAQ nº 14. La fecha de expedición sigue sin poder retroceder (ADR-005).
- **Comprobación del anterior:** antes de añadir un registro se recalcula el último y se compara con la cabeza. Si no cuadra, no se emite y se avisa. En VERI\*FACTU es voluntario (arts. 3 y 7.i).
- **Reinicios de la demo:** se borra la base de datos entera. Las empresas nuevas reciben otro número de instalación. Los números de factura se repiten, y no importa, porque la 1.0.0 no envía nada. Si la 1.1.0 llegara a enviar a un servicio que recuerde los registros, haría falta un sufijo en la serie.

### Consecuencias

- Bien, porque cada empresa se puede comprobar y exportar por separado.
- Bien, porque el orden de bloqueos del ADR-005 no cambia.
- Mal, porque las emisiones de una empresa van de una en una, también en series distintas.
- Mal, porque si la comprobación del anterior falla, la empresa no puede facturar hasta que alguien lo mire. Es preferible a seguir encadenando sobre algo alterado.
- Pendiente: el verificador recorre una empresa cada vez, cuando alguien lo pide. No hay ningún proceso que las recorra todas.

### Confirmación

- 50 hilos emiten 1000 facturas y la cadena queda entera, con posiciones de 1 a 1000.
- Dos series y una anulación comparten la cadena.
- Dos empresas tienen cadenas distintas y no se esperan.
- El bloque `SistemaInformatico` coincide con la configuración, con la build y con el número de instalación de la empresa.

## Pros y contras de las opciones

- **UUID aleatorio.** Bien, porque no se repite aunque se borre la base. Mal, porque no dice nada a quien lo lee.
- **Fecha y contador**, el ejemplo de la FAQ. Bien, porque se lee. Mal, porque dos instalaciones podrían coincidir.
- **En la configuración.** Mal, porque hay uno por empresa y las empresas viven en la base de datos.

## Más información

- [`m0/04-05-multiempresa-y-fiscal.md`](../m0/04-05-multiempresa-y-fiscal.md), §A.2 a §A.4.
- ADR-005 (bloqueos), ADR-007 (inmutabilidad) y ADR-012 (productor).
