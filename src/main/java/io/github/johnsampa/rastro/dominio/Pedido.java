package io.github.johnsampa.rastro.dominio;

import java.time.Instant;

/**
 * Pedido de um comprador. cliqueId liga o pedido ao clique que o originou (atribuição).
 * Quando é nulo, a venda não veio de nenhum link de creator.
 */
public record Pedido(
        String codigo,
        String produtoCodigo,
        String emailComprador,
        MetodoPagamento metodo,
        Instant criadoEm,
        StatusPagamento status,
        Instant aprovadoEm,
        String cliqueId,
        Instant reembolsadoEm,
        String motivoReembolso) {

    public boolean foiReembolsado() {
        return reembolsadoEm != null;
    }
}
