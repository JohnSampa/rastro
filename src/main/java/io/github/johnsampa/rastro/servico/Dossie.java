package io.github.johnsampa.rastro.servico;

import java.util.List;

/**
 * Caso montado para o atendimento humano quando o agente não consegue comprovar o que aconteceu.
 * No protótipo o dossiê não é gravado em lugar nenhum: a ferramenta só o monta.
 */
public record Dossie(
        String id,
        String creator,
        String relatoDoCreator,
        String pedido,
        List<String> oQueJaFoiVerificado,
        List<String> oQueFaltaVerificar,
        String fila,
        String mensagemParaOCreator) {
}
