package io.github.johnsampa.rastro.dominio;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Saque feito pelo creator, com os pedidos cujas comissões entraram nele. */
public record Saque(String id, String creatorCodigo, BigDecimal valor, Instant pagoEm, List<String> pedidos) {
}
