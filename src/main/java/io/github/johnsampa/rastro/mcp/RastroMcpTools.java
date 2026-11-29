package io.github.johnsampa.rastro.mcp;

import java.util.List;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpTool.McpAnnotations;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import io.github.johnsampa.rastro.servico.Dossie;
import io.github.johnsampa.rastro.servico.RastroService;
import io.github.johnsampa.rastro.servico.Rastreio;
import io.github.johnsampa.rastro.servico.Saldo;
import io.github.johnsampa.rastro.servico.VendaResumo;

/**
 * Ferramentas (tools) do Rastro para agentes de IA, via MCP.
 *
 * Esta classe não tem regra de negócio: só traduz a chamada do agente para o RastroService.
 * As descrições são escritas para o modelo e repetem a regra central: só afirmar o que a
 * ferramenta comprovou.
 */
@Component
public class RastroMcpTools {

    private final RastroService rastro;

    public RastroMcpTools(RastroService rastro) {
        this.rastro = rastro;
    }

    @McpTool(name = "vendasDoCreator",
            description = "Lista as vendas atribuídas ao link do creator no período, com data, produto, método de "
                    + "pagamento, comprador (e-mail mascarado), valor e status da comissão. Use primeiro quando o creator "
                    + "não souber o código do pedido (ex.: 'vendi dia 12 e não caiu'). Se a venda citada não aparecer "
                    + "aqui, NÃO invente um motivo: use abrirDossie.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true, openWorldHint = false))
    public List<VendaResumo> vendasDoCreator(
            @McpToolParam(description = "Código do creator, ex.: ANA") String creator,
            @McpToolParam(description = "Período em dias, de 1 a 90. Padrão: 30", required = false) Integer dias) {
        return rastro.vendasDoCreator(creator, dias == null ? 30 : dias);
    }

    @McpTool(name = "rastrearComissao",
            description = "Refaz a cadeia de um pedido (link, pedido, pagamento, estorno, liberação e saque) e "
                    + "devolve o status de cada etapa com a evidência e a origem do dado, o status da comissão e uma "
                    + "conclusão. Explique ao creator usando SÓ a conclusão e as evidências. Se comprovado = false, "
                    + "não explique o motivo: use abrirDossie.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true, openWorldHint = false))
    public Rastreio rastrearComissao(
            @McpToolParam(description = "Código do creator, ex.: ANA") String creator,
            @McpToolParam(description = "Código do pedido, ex.: RS-1043") String pedido) {
        return rastro.rastrear(creator, pedido);
    }

    @McpTool(name = "saldoDoCreator",
            description = "Mostra quanto o creator tem disponível para saque, em garantia, aguardando pagamento, "
                    + "cancelado por reembolso e já sacado. Use para perguntas gerais como 'quanto tenho para receber?'.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true, openWorldHint = false))
    public Saldo saldoDoCreator(
            @McpToolParam(description = "Código do creator, ex.: ANA") String creator) {
        return rastro.saldo(creator);
    }

    @McpTool(name = "abrirDossie",
            description = "Monta o caso para uma pessoa do atendimento quando não há evidência suficiente (venda que "
                    + "não aparece, pedido não comprovado, dúvida que as outras ferramentas não explicam). Traz o que já "
                    + "foi verificado, o que falta verificar e a mensagem para o creator. No protótipo, não grava nada.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true, openWorldHint = false))
    public Dossie abrirDossie(
            @McpToolParam(description = "Código do creator, ex.: ANA") String creator,
            @McpToolParam(description = "O relato do creator, com as palavras dele") String relato,
            @McpToolParam(description = "Código do pedido, se o creator souber", required = false) String pedido) {
        return rastro.abrirDossie(creator, relato, pedido);
    }
}
