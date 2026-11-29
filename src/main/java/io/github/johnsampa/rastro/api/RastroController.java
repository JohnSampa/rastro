package io.github.johnsampa.rastro.api;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import io.github.johnsampa.rastro.servico.Dossie;
import io.github.johnsampa.rastro.servico.RastroService;
import io.github.johnsampa.rastro.servico.Rastreio;
import io.github.johnsampa.rastro.servico.RecursoNaoEncontradoException;
import io.github.johnsampa.rastro.servico.Saldo;
import io.github.johnsampa.rastro.servico.VendaResumo;

/**
 * As mesmas consultas das tools MCP, em REST. Servem para testar sem um cliente MCP e para gerar
 * os dados da página de demonstração (scripts/gerar-demo.sh).
 */
@RestController
@RequestMapping("/api/creators/{creator}")
public class RastroController {

    private final RastroService rastro;

    public RastroController(RastroService rastro) {
        this.rastro = rastro;
    }

    @GetMapping("/vendas")
    public List<VendaResumo> vendas(@PathVariable String creator, @RequestParam(defaultValue = "30") int dias) {
        return rastro.vendasDoCreator(creator, dias);
    }

    @GetMapping("/pedidos/{pedido}/rastreio")
    public Rastreio rastreio(@PathVariable String creator, @PathVariable String pedido) {
        return rastro.rastrear(creator, pedido);
    }

    @GetMapping("/saldo")
    public Saldo saldo(@PathVariable String creator) {
        return rastro.saldo(creator);
    }

    @PostMapping("/dossies")
    public Dossie dossie(@PathVariable String creator, @RequestBody PedidoDossie corpo) {
        return rastro.abrirDossie(creator, corpo.relato(), corpo.pedido());
    }

    public record PedidoDossie(String relato, String pedido) {
    }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, String> naoEncontrado(RecursoNaoEncontradoException e) {
        return Map.of("erro", e.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> invalido(IllegalArgumentException e) {
        return Map.of("erro", e.getMessage());
    }
}
