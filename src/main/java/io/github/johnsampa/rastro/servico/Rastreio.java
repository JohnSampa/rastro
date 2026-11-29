package io.github.johnsampa.rastro.servico;

import java.math.BigDecimal;
import java.util.List;

/**
 * Resultado da investigação de uma venda. comprovado = false significa que o agente não deve
 * explicar o motivo, e sim encaminhar o caso para uma pessoa (abrirDossie).
 */
public record Rastreio(
        String creator,
        String pedido,
        String produto,
        BigDecimal valorComissao,
        StatusComissao statusComissao,
        boolean comprovado,
        String conclusao,
        List<Etapa> etapas,
        String proximoPasso,
        String consultadoEm) {
}
