package io.github.lucasprezfdez.huella.facturacion.calculo;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.lucasprezfdez.huella.comun.Importe;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.stream.Stream;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Combinators;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import org.junit.jupiter.api.Test;

class TotalesTest {

    private static final BigDecimal SIN_RETENCION = BigDecimal.ZERO;

    @Test
    void ejemplosDelAdr006() {
        var totales = Totales.calcular(List.of(linea("1", "134.50", "0", "21")), SIN_RETENCION);
        assertThat(totales.cuota()).hasToString("28.25"); // con double saldría 28.24
        assertThat(totales.total()).hasToString("162.75");

        var conRetencion = Totales.calcular(List.of(linea("1", "1000.05", "0", "21")), new BigDecimal("15"));
        assertThat(conRetencion.retencion()).hasToString("150.01");
        assertThat(conRetencion.aPagar()).isEqualTo(conRetencion.total().menos(Importe.de("150.01")));
    }

    @Test
    void agrupaPorTipoDeMayorAMenor() {
        var totales = Totales.calcular(List.of(linea("2", "10", "0", "4"), linea("1", "100", "10", "21"), linea("1", "5", "0", "4.00")), SIN_RETENCION);
        assertThat(totales.desgloses()).extracting(d -> d.tipoIva().toPlainString(), d -> d.base().toString(), d -> d.cuota().toString())
                .containsExactly(org.assertj.core.groups.Tuple.tuple("21.00", "90.00", "18.90"),
                        org.assertj.core.groups.Tuple.tuple("4.00", "25.00", "1.00"));
    }

    @Property
    void todoCuadraConIgualdadExacta(@ForAll("lineas") List<LineaCalculo> lineas, @ForAll("retenciones") BigDecimal retencion) {
        var t = Totales.calcular(lineas, retencion);
        for (var d : t.desgloses()) {
            var suma = lineas.stream().filter(l -> l.tipoIva().compareTo(d.tipoIva()) == 0).map(LineaCalculo::importe)
                    .reduce(Importe.CERO, Importe::mas);
            assertThat(d.base()).isEqualTo(suma);
            BigDecimal exacta = d.base().valor().multiply(d.tipoIva()).movePointLeft(2);
            assertThat(d.cuota().valor().subtract(exacta).abs()).isLessThanOrEqualTo(new BigDecimal("0.005"));
        }
        assertThat(t.base()).isEqualTo(lineas.stream().map(LineaCalculo::importe).reduce(Importe.CERO, Importe::mas));
        assertThat(t.cuota()).isEqualTo(t.desgloses().stream().map(Totales.Desglose::cuota).reduce(Importe.CERO, Importe::mas));
        assertThat(t.total()).isEqualTo(t.base().mas(t.cuota()));
        assertThat(t.aPagar().mas(t.retencion())).isEqualTo(t.total());
    }

    @Property
    void laRetencionNoCambiaElTotal(@ForAll("lineas") List<LineaCalculo> lineas, @ForAll("retenciones") BigDecimal retencion) {
        assertThat(Totales.calcular(lineas, retencion).total()).isEqualTo(Totales.calcular(lineas, SIN_RETENCION).total());
    }

    @Property
    void elOrdenDeLasLineasNoImporta(@ForAll("lineas") List<LineaCalculo> lineas, @ForAll Random azar) {
        var otras = new ArrayList<>(lineas);
        Collections.shuffle(otras, azar);
        assertThat(Totales.calcular(otras, SIN_RETENCION)).isEqualTo(Totales.calcular(lineas, SIN_RETENCION));
    }

    @Property
    void unaFacturaMasSuAbonoTotalDaCero(@ForAll("lineas") List<LineaCalculo> lineas, @ForAll("retenciones") BigDecimal retencion) {
        var factura = Totales.calcular(lineas, retencion);
        var abono = Totales.calcular(lineas.stream()
                .map(l -> new LineaCalculo(l.cantidad().negate(), l.precio(), l.descuento(), l.tipoIva())).toList(), retencion);
        assertThat(factura.retencion().mas(abono.retencion())).isEqualTo(Importe.CERO);
        assertThat(factura.total().mas(abono.total())).isEqualTo(Importe.CERO);
        for (int i = 0; i < factura.desgloses().size(); i++) {
            assertThat(factura.desgloses().get(i).base().mas(abono.desgloses().get(i).base())).isEqualTo(Importe.CERO);
            assertThat(factura.desgloses().get(i).cuota().mas(abono.desgloses().get(i).cuota())).isEqualTo(Importe.CERO);
        }
    }

    @Provide
    Arbitrary<List<LineaCalculo>> lineas() {
        return Combinators.combine(decimal("-9999", "9999", 3), decimal("0", "99999", 6), decimal("0", "100", 2),
                Arbitraries.of(Stream.of("21", "10", "4").map(BigDecimal::new).toList())).as(LineaCalculo::new)
                .list().ofMinSize(1).ofMaxSize(20);
    }

    @Provide
    Arbitrary<BigDecimal> retenciones() {
        return Arbitraries.of(BigDecimal.ZERO, new BigDecimal("7"), new BigDecimal("15"));
    }

    private static Arbitrary<BigDecimal> decimal(String min, String max, int decimales) {
        return Arbitraries.bigDecimals().between(new BigDecimal(min), new BigDecimal(max)).ofScale(decimales);
    }

    private static LineaCalculo linea(String cantidad, String precio, String descuento, String iva) {
        return new LineaCalculo(new BigDecimal(cantidad), new BigDecimal(precio), new BigDecimal(descuento), new BigDecimal(iva));
    }
}
