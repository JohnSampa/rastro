package io.github.johnsampa.rastro.dados;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

import io.github.johnsampa.rastro.dominio.Clique;
import io.github.johnsampa.rastro.dominio.Creator;
import io.github.johnsampa.rastro.dominio.MetodoPagamento;
import io.github.johnsampa.rastro.dominio.Pedido;
import io.github.johnsampa.rastro.dominio.Produto;
import io.github.johnsampa.rastro.dominio.Saque;
import io.github.johnsampa.rastro.dominio.StatusPagamento;

/**
 * Base em memória com dados FICTÍCIOS. Ela substitui, no protótipo, as tabelas de cliques,
 * pedidos, pagamentos e saques de uma plataforma real.
 *
 * Os pedidos da creator ANA cobrem os casos mais comuns de dúvida sobre comissão:
 * RS-1031 sacada, RS-1043 cancelada por reembolso, RS-1047 em garantia, RS-1050 boleto pendente.
 * O RS-1049 não veio de link nenhum, e o RS-1048 é de outro creator (serve para testar privacidade).
 */
@Component
public class BaseFicticia {

    public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private final List<Creator> creators = List.of(
            new Creator("ANA", "Ana Make", "rastro.demo/l/ana-make"),
            new Creator("BETO", "Beto Skincare", "rastro.demo/l/beto-skin"));

    private final List<Produto> produtos = List.of(
            new Produto("CURSO-MAKE", "Curso de Maquiagem do Zero", new BigDecimal("129.00"), new BigDecimal("30"), 7),
            new Produto("MENTORIA-PELE", "Mentoria Pele Saudável", new BigDecimal("297.00"), new BigDecimal("20"), 7));

    private final List<Clique> cliques = List.of(
            new Clique("CLK-480", "ANA", "MENTORIA-PELE", em("2026-11-03T13:58")),
            new Clique("CLK-501", "ANA", "CURSO-MAKE", em("2026-11-12T19:42")),
            new Clique("CLK-530", "ANA", "CURSO-MAKE", em("2026-11-24T21:10")),
            new Clique("CLK-541", "BETO", "MENTORIA-PELE", em("2026-11-22T08:30")),
            new Clique("CLK-560", "ANA", "CURSO-MAKE", em("2026-11-28T10:02")));

    private final List<Pedido> pedidos = List.of(
            new Pedido("RS-1031", "MENTORIA-PELE", "marina.alves@email.com", MetodoPagamento.PIX,
                    em("2026-11-03T14:05"), StatusPagamento.APROVADO, em("2026-11-03T14:06"), "CLK-480", null, null),
            new Pedido("RS-1043", "CURSO-MAKE", "joana.lima@email.com", MetodoPagamento.CARTAO,
                    em("2026-11-12T19:49"), StatusPagamento.APROVADO, em("2026-11-12T19:51"), "CLK-501",
                    em("2026-11-15T10:03"), "Comprador pediu reembolso dentro do prazo de garantia"),
            new Pedido("RS-1047", "CURSO-MAKE", "carla.souza@email.com", MetodoPagamento.CARTAO,
                    em("2026-11-24T21:15"), StatusPagamento.APROVADO, em("2026-11-24T21:16"), "CLK-530", null, null),
            new Pedido("RS-1048", "MENTORIA-PELE", "paulo.reis@email.com", MetodoPagamento.CARTAO,
                    em("2026-11-22T08:41"), StatusPagamento.APROVADO, em("2026-11-22T08:42"), "CLK-541", null, null),
            new Pedido("RS-1049", "CURSO-MAKE", "bianca.rocha@email.com", MetodoPagamento.PIX,
                    em("2026-11-20T16:30"), StatusPagamento.APROVADO, em("2026-11-20T16:31"), null, null, null),
            new Pedido("RS-1050", "CURSO-MAKE", "lucas.melo@email.com", MetodoPagamento.BOLETO,
                    em("2026-11-28T10:15"), StatusPagamento.AGUARDANDO, null, "CLK-560", null, null));

    private final List<Saque> saques = List.of(
            new Saque("SQ-12", "ANA", new BigDecimal("59.40"), em("2026-11-20T09:00"), List.of("RS-1031")));

    public Optional<Creator> creator(String codigo) {
        return creators.stream().filter(c -> c.codigo().equalsIgnoreCase(codigo)).findFirst();
    }

    public Optional<Produto> produto(String codigo) {
        return produtos.stream().filter(p -> p.codigo().equals(codigo)).findFirst();
    }

    public Optional<Clique> clique(String id) {
        return cliques.stream().filter(c -> c.id().equals(id)).findFirst();
    }

    public Optional<Pedido> pedido(String codigo) {
        return pedidos.stream().filter(p -> p.codigo().equalsIgnoreCase(codigo)).findFirst();
    }

    public List<Pedido> pedidos() {
        return pedidos;
    }

    public Optional<Saque> saqueComPedido(String codigoPedido) {
        return saques.stream().filter(s -> s.pedidos().contains(codigoPedido)).findFirst();
    }

    private static Instant em(String horarioDeBrasilia) {
        return LocalDateTime.parse(horarioDeBrasilia).atZone(FUSO).toInstant();
    }
}
