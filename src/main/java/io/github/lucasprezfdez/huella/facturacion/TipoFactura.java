package io.github.lucasprezfdez.huella.facturacion;

import java.util.Set;

/** Claves de la lista L2 de la orden que cubre la primera versión. */
public enum TipoFactura {
    F1(Serie.Tipo.ORDINARIA), F2(Serie.Tipo.SIMPLIFICADA),
    R1(Serie.Tipo.RECTIFICATIVA), R4(Serie.Tipo.RECTIFICATIVA), R5(Serie.Tipo.RECTIFICATIVA_SIMPLIFICADA);

    private final Serie.Tipo serie;

    TipoFactura(Serie.Tipo serie) {
        this.serie = serie;
    }

    public boolean esRectificativa() {
        return this != F1 && this != F2;
    }

    /** Las simplificadas, y su rectificativa, van sin destinatario. */
    public boolean llevaCliente() {
        return this != F2 && this != R5;
    }

    /** En una serie de pruebas caben F1 y F2 (ADR-005). */
    boolean cabeEn(Serie.Tipo tipo) {
        return tipo == serie || (tipo == Serie.Tipo.PRUEBAS && !esRectificativa());
    }

    /** Con qué tipos se rectifica esta factura. */
    Set<TipoFactura> rectificativas() {
        return switch (this) {
            case F1 -> Set.of(R1, R4);
            case F2 -> Set.of(R5);
            default -> Set.of();
        };
    }
}
