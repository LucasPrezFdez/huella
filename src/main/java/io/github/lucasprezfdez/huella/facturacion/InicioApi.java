package io.github.lucasprezfdez.huella.facturacion;

import io.github.lucasprezfdez.huella.comun.Importe;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** Lo que se mira al empezar el día: cuánto se ha facturado y cobrado, cuánto falta por cobrar y qué está sin terminar. */
@RestController
class InicioApi {

    private static final int MESES = 12;

    record MesVista(YearMonth mes, Importe base) { }

    record SumaVista(long facturas, Importe importe) {

        static SumaVista de(Saldos.Suma s) {
            return new SumaVista(s.facturas(), new Importe(s.importe()));
        }
    }

    record PorCobrar(UUID facturaId, String numero, String cliente, Importe pendiente, LocalDate vencimiento, Saldo.Estado estado) { }

    /** {@code meses}: los doce últimos, del más antiguo al actual, también los que están a cero. */
    record InicioVista(boolean sinFacturas, List<MesVista> meses, Importe esteAnio, Importe cobradoEsteAnio, SumaVista porCobrar, SumaVista vencido, long borradores,
            List<PorCobrar> urgentes) { }

    private final Facturas facturas;
    private final Saldos saldos;
    private final Cobros cobros;
    private final FacturadoPorMes facturado;
    private final Clock reloj;

    InicioApi(Facturas facturas, Saldos saldos, Cobros cobros, FacturadoPorMes facturado, Clock reloj) {
        this.facturas = facturas;
        this.saldos = saldos;
        this.cobros = cobros;
        this.facturado = facturado;
        this.reloj = reloj;
    }

    @GetMapping("/api/empresas/{empresaId}/inicio")
    @Transactional(readOnly = true)
    public InicioVista ver(@PathVariable UUID empresaId) {
        var hoy = LocalDate.now(reloj);
        var primero = YearMonth.from(hoy).minusMonths(MESES - 1);
        var bases = facturado.findByMesGreaterThanEqual(primero.atDay(1)).stream()
                .collect(Collectors.toMap(m -> YearMonth.from(m.getMes()), m -> new Importe(m.getBase())));
        var meses = IntStream.range(0, MESES).mapToObj(primero::plusMonths)
                .map(m -> new MesVista(m, bases.getOrDefault(m, Importe.CERO))).toList();
        var esteAnio = meses.stream().filter(m -> m.mes().getYear() == hoy.getYear()).map(MesVista::base).reduce(Importe.CERO, Importe::mas);

        var urgentes = saldos.masUrgentes();
        var porId = facturas.findAllById(urgentes.stream().map(Saldo::getFacturaId).toList()).stream()
                .collect(Collectors.toMap(Factura::getId, Function.identity()));
        return new InicioVista(facturas.count() == 0, meses, esteAnio, new Importe(cobros.cobradoDesde(hoy.withDayOfYear(1))),
                SumaVista.de(saldos.porCobrar()), SumaVista.de(saldos.vencido(hoy)),
                facturas.countByEstado(Factura.Estado.BORRADOR), urgentes.stream().map(s -> {
                    var f = porId.get(s.getFacturaId());
                    return new PorCobrar(f.getId(), f.getNumSerie(), f.getClienteNombre(), new Importe(s.getPendiente()), s.getVencimiento(), s.estado(hoy));
                }).toList());
    }
}
