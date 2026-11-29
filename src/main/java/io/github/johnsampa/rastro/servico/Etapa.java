package io.github.johnsampa.rastro.servico;

/**
 * Uma etapa da cadeia link → pedido → pagamento → estorno → liberação → saque.
 * evidencia diz qual registro comprova a etapa, e origem diz de onde ele veio.
 */
public record Etapa(String nome, StatusEtapa status, String descricao, String evidencia, String origem) {
}
