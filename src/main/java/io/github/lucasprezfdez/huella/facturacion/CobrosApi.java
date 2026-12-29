package io.github.lucasprezfdez.huella.facturacion;

import io.github.lucasprezfdez.huella.comun.Importe;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/empresas/{empresaId}/facturas/{facturaId}/cobros")
class CobrosApi {

    record NuevoCobro(
            @NotNull(message = "Elige la fecha") LocalDate fecha,
            @NotNull(message = "Escribe el importe") @Digits(integer = 9, fraction = 2, message = "Como mucho, 2 decimales") BigDecimal importe,
            @NotNull(message = "Elige cómo") MedioDeCobro medio) { }

    record CobroVista(UUID id, LocalDate fecha, Importe importe, MedioDeCobro medio) {

        static CobroVista de(Cobro c) {
            return new CobroVista(c.getId(), c.getFecha(), c.getImporte(), c.getMedio());
        }
    }

    /** Sin {@code estado} ni importes, la factura no se cobra: es un borrador, una rectificativa, una de pruebas o está anulada. */
    record CobrosVista(Saldo.Estado estado, Importe pendiente, Importe cobrado, LocalDate vencimiento, List<CobroVista> cobros) { }

    private final Facturas facturas;
    private final Cobros cobros;
    private final Saldos saldos;
    private final Cobranza cobranza;
    private final Clock reloj;

    CobrosApi(Facturas facturas, Cobros cobros, Saldos saldos, Cobranza cobranza, Clock reloj) {
        this.facturas = facturas;
        this.cobros = cobros;
        this.saldos = saldos;
        this.cobranza = cobranza;
        this.reloj = reloj;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public CobrosVista listar(@PathVariable UUID empresaId, @PathVariable UUID facturaId) {
        if (!facturas.existsById(facturaId)) {
            throw Borradores.noExiste();
        }
        return saldos.findById(facturaId).map(s -> new CobrosVista(s.estado(LocalDate.now(reloj)), new Importe(s.getPendiente()),
                        new Importe(s.getCobrado()), s.getVencimiento(),
                        cobros.findByFacturaIdOrderByFechaAscAnotadoAsc(facturaId).stream().map(CobroVista::de).toList()))
                .orElseGet(() -> new CobrosVista(null, null, null, null, List.of()));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void anotar(@PathVariable UUID empresaId, @PathVariable UUID facturaId, @Valid @RequestBody NuevoCobro nuevo) {
        cobranza.anotar(empresaId, facturaId, nuevo.fecha(), nuevo.importe(), nuevo.medio());
    }

    @DeleteMapping("/{cobroId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void quitar(@PathVariable UUID empresaId, @PathVariable UUID facturaId, @PathVariable UUID cobroId) {
        cobranza.quitar(facturaId, cobroId);
    }
}
