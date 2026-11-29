package io.github.johnsampa.rastro.mcp;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Teste de ponta a ponta do protocolo: sobe o servidor numa porta real e conversa com o endpoint
 * /mcp em JSON-RPC, como um cliente MCP (Claude, Cursor...) faria. Também confere a API REST.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class McpEndpointTest {

    @Value("${local.server.port}")
    private int porta;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void clienteMcpListaEChamaAsFerramentas() throws Exception {
        HttpResponse<String> init = enviar(null, """
                {"jsonrpc":"2.0","id":1,"method":"initialize","params":{
                  "protocolVersion":"2025-06-18","capabilities":{},
                  "clientInfo":{"name":"teste","version":"1.0"}}}""");
        assertThat(init.statusCode()).isEqualTo(200);
        assertThat(init.body()).contains("rastro").contains("abrirDossie");

        String sessao = init.headers().firstValue("Mcp-Session-Id").orElseThrow();
        enviar(sessao, """
                {"jsonrpc":"2.0","method":"notifications/initialized"}""");

        String ferramentas = enviar(sessao, """
                {"jsonrpc":"2.0","id":2,"method":"tools/list"}""").body();
        assertThat(ferramentas).contains("vendasDoCreator", "rastrearComissao", "saldoDoCreator", "abrirDossie");

        String chamada = enviar(sessao, """
                {"jsonrpc":"2.0","id":3,"method":"tools/call",
                 "params":{"name":"rastrearComissao","arguments":{"creator":"ANA","pedido":"RS-1043"}}}""").body();
        assertThat(chamada).contains("CANCELADA_POR_REEMBOLSO").contains("\"isError\":false");
    }

    @Test
    void apiRestDevolveORastreio() throws Exception {
        HttpResponse<String> r = http.send(HttpRequest.newBuilder(
                URI.create("http://localhost:" + porta + "/api/creators/ANA/pedidos/RS-1047/rastreio")).build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(r.statusCode()).isEqualTo(200);
        assertThat(r.body()).contains("EM_GARANTIA");

        HttpResponse<String> erro = http.send(HttpRequest.newBuilder(
                URI.create("http://localhost:" + porta + "/api/creators/XYZ/saldo")).build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(erro.statusCode()).isEqualTo(404);
    }

    private HttpResponse<String> enviar(String sessao, String json) throws Exception {
        HttpRequest.Builder req = HttpRequest.newBuilder(URI.create("http://localhost:" + porta + "/mcp"))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json, text/event-stream")
                .POST(HttpRequest.BodyPublishers.ofString(json));
        if (sessao != null) {
            req.header("Mcp-Session-Id", sessao).header("MCP-Protocol-Version", "2025-06-18");
        }
        return http.send(req.build(), HttpResponse.BodyHandlers.ofString());
    }
}
