package io.github.lucasprezfdez.huella.empresas;

import java.util.UUID;

/** Se publica dentro de la transacción que da de alta la empresa. */
public record EmpresaCreada(UUID empresaId) { }
