package io.github.johnsampa.rastro.servico;

import java.math.BigDecimal;

/** Venda atribuída ao creator, com o e-mail do comprador mascarado. */
public record VendaResumo(
        String pedido,
        String data,
        String produto,
        String metodo,
        String comprador,
        BigDecimal valorComissao,
        StatusComissao statusComissao) {
}
