package io.github.johnsampa.rastro.servico;

import java.math.BigDecimal;

/** Visão da carteira do creator, separada por situação da comissão. */
public record Saldo(
        String creator,
        BigDecimal disponivelParaSaque,
        BigDecimal emGarantia,
        BigDecimal aguardandoPagamento,
        BigDecimal canceladoPorReembolso,
        BigDecimal jaSacado,
        String consultadoEm) {
}
