package io.github.johnsampa.rastro.servico;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import io.github.johnsampa.rastro.dados.BaseFicticia;
import io.github.johnsampa.rastro.dominio.Clique;
import io.github.johnsampa.rastro.dominio.Creator;
import io.github.johnsampa.rastro.dominio.MetodoPagamento;
import io.github.johnsampa.rastro.dominio.Pedido;
import io.github.johnsampa.rastro.dominio.Produto;
import io.github.johnsampa.rastro.dominio.Saque;
import io.github.johnsampa.rastro.dominio.StatusPagamento;

/**
 * Regras do Rastro. Tudo aqui é determinístico e somente leitura: a IA não decide o status da
 * comissão, só explica o que este serviço comprovou.
 *
 * Regra central: o creator só vê pedidos que vieram de um clique no link dele. Se o pedido não
 * existe ou não é dele, a resposta é a mesma ("não comprovado"), para não vazar dados de outras
 * pessoas.
 */
@Service
public class RastroService {

    private static final DateTimeFormatter DATA_HORA =
            DateTimeFormatter.ofPattern("dd/MM 'às' HH'h'mm").withZone(BaseFicticia.FUSO);
    private static final DateTimeFormatter DATA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(BaseFicticia.FUSO);

    private final BaseFicticia base;
    private final Clock clock;

    public RastroService(BaseFicticia base, Clock clock) {
        this.base = base;
        this.clock = clock;
    }

    /** Vendas atribuídas ao creator nos últimos N dias, da mais recente para a mais antiga. */
    public List<VendaResumo> vendasDoCreator(String creatorCodigo, int dias) {
        Creator creator = creatorOuErro(creatorCodigo);
        if (dias < 1 || dias > 90) {
            throw new IllegalArgumentException("O período deve ser de 1 a 90 dias");
        }
        Instant desde = agora().minus(dias, ChronoUnit.DAYS);
        return base.pedidos().stream()
                .filter(p -> pertenceAo(creator, p))
                .filter(p -> !p.criadoEm().isBefore(desde))
                .sorted(Comparator.comparing(Pedido::criadoEm).reversed())
                .map(p -> {
                    Produto produto = produtoDo(p);
                    return new VendaResumo(p.codigo(), DATA.format(p.criadoEm()), produto.nome(),
                            p.metodo().name(), mascararEmail(p.emailComprador()),
                            comissao(produto), statusComissao(p, produto));
                })
                .toList();
    }

    /** Refaz a cadeia de um pedido e diz em que etapa a comissão está, com a evidência de cada uma. */
    public Rastreio rastrear(String creatorCodigo, String codigoPedido) {
        Creator creator = creatorOuErro(creatorCodigo);
        Optional<Pedido> encontrado = base.pedido(codigoPedido).filter(p -> pertenceAo(creator, p));
        if (encontrado.isEmpty()) {
            return naoComprovado(creator, codigoPedido);
        }

        Pedido pedido = encontrado.get();
        Produto produto = produtoDo(pedido);
        Clique clique = base.clique(pedido.cliqueId()).orElseThrow();
        StatusComissao status = statusComissao(pedido, produto);
        BigDecimal valor = comissao(produto);

        List<Etapa> etapas = new ArrayList<>();
        etapas.add(new Etapa("Link", StatusEtapa.OK,
                "Clique no seu link em " + DATA_HORA.format(clique.quando()),
                "clique " + clique.id(), "registro de cliques"));
        etapas.add(new Etapa("Pedido", StatusEtapa.OK,
                "Pedido criado em " + DATA_HORA.format(pedido.criadoEm()) + ", "
                        + minutosEntre(clique.quando(), pedido.criadoEm()) + " min depois do clique, e atribuído a você",
                "pedido " + pedido.codigo(), "pedidos"));
        etapas.add(etapaPagamento(pedido));
        etapas.add(etapaEstorno(pedido));
        etapas.add(etapaLiberacao(pedido, produto));
        etapas.add(etapaSaque(pedido, produto));

        return new Rastreio(creator.codigo(), pedido.codigo(), produto.nome(), valor, status, true,
                conclusao(pedido, produto, status, valor), etapas, proximoPasso(status), DATA_HORA.format(agora()));
    }

    /** Quanto o creator tem em cada situação. */
    public Saldo saldo(String creatorCodigo) {
        Creator creator = creatorOuErro(creatorCodigo);
        BigDecimal disponivel = BigDecimal.ZERO;
        BigDecimal garantia = BigDecimal.ZERO;
        BigDecimal aguardando = BigDecimal.ZERO;
        BigDecimal cancelado = BigDecimal.ZERO;
        BigDecimal sacado = BigDecimal.ZERO;
        for (Pedido p : base.pedidos()) {
            if (!pertenceAo(creator, p)) {
                continue;
            }
            Produto produto = produtoDo(p);
            BigDecimal valor = comissao(produto);
            switch (statusComissao(p, produto)) {
                case DISPONIVEL_PARA_SAQUE -> disponivel = disponivel.add(valor);
                case EM_GARANTIA -> garantia = garantia.add(valor);
                case AGUARDANDO_PAGAMENTO -> aguardando = aguardando.add(valor);
                case CANCELADA_POR_REEMBOLSO -> cancelado = cancelado.add(valor);
                case SACADA -> sacado = sacado.add(valor);
                default -> { }
            }
        }
        return new Saldo(creator.codigo(), disponivel, garantia, aguardando, cancelado, sacado,
                DATA_HORA.format(agora()));
    }

    /**
     * Monta o caso para uma pessoa do atendimento quando não há evidência suficiente.
     * Não grava nada: no protótipo, só devolve o dossiê pronto.
     */
    public Dossie abrirDossie(String creatorCodigo, String relato, String codigoPedido) {
        Creator creator = creatorOuErro(creatorCodigo);
        List<String> verificado = new ArrayList<>();
        List<VendaResumo> vendas = vendasDoCreator(creator.codigo(), 30);
        verificado.add("Vendas atribuídas ao link " + creator.link() + " nos últimos 30 dias: " + vendas.size()
                + (vendas.isEmpty() ? "" : " (" + String.join(", ", vendas.stream().map(VendaResumo::pedido).toList()) + ")"));
        if (codigoPedido != null && !codigoPedido.isBlank()) {
            Rastreio r = rastrear(creator.codigo(), codigoPedido);
            verificado.add("Pedido " + codigoPedido + ": " + (r.comprovado()
                    ? "comprovado, status " + r.statusComissao()
                    : "não há clique do link do creator associado a ele"));
        }

        List<String> falta = List.of(
                "Confirmar com o comprador ou com a marca se a compra foi feita a partir do link do creator",
                "Verificar se o comprador usou outro dispositivo ou navegador (o clique pode não ter sido associado)",
                "Verificar se houve cupom ou link de outro creator na mesma compra");

        String id = "DOS-" + Integer.toHexString((creator.codigo() + relato + codigoPedido).hashCode()).toUpperCase();
        return new Dossie(id, creator.codigo(), relato, codigoPedido, verificado, falta, "Atendimento ao creator",
                "Não encontrei evidência suficiente para explicar o que aconteceu, então não vou chutar. "
                        + "Encaminhei o caso " + id + " para o time de atendimento com tudo o que já verifiquei.");
    }

    // ---- regras ----

    StatusComissao statusComissao(Pedido p, Produto produto) {
        if (p.status() == StatusPagamento.AGUARDANDO) {
            return StatusComissao.AGUARDANDO_PAGAMENTO;
        }
        if (p.status() == StatusPagamento.RECUSADO) {
            return StatusComissao.PAGAMENTO_RECUSADO;
        }
        if (p.foiReembolsado()) {
            return StatusComissao.CANCELADA_POR_REEMBOLSO;
        }
        if (agora().isBefore(fimDaGarantia(p, produto))) {
            return StatusComissao.EM_GARANTIA;
        }
        return base.saqueComPedido(p.codigo()).isPresent()
                ? StatusComissao.SACADA
                : StatusComissao.DISPONIVEL_PARA_SAQUE;
    }

    private Etapa etapaPagamento(Pedido p) {
        return switch (p.status()) {
            case AGUARDANDO -> new Etapa("Pagamento", StatusEtapa.PENDENTE,
                    (p.metodo() == MetodoPagamento.BOLETO ? "Boleto emitido" : "Pagamento iniciado")
                            + " em " + DATA_HORA.format(p.criadoEm()) + " e ainda não compensado",
                    "pedido " + p.codigo() + " com status AGUARDANDO", "pagamentos");
            case RECUSADO -> new Etapa("Pagamento", StatusEtapa.FALHOU,
                    "Pagamento recusado", "pedido " + p.codigo() + " com status RECUSADO", "pagamentos");
            case APROVADO -> new Etapa("Pagamento", StatusEtapa.OK,
                    "Pagamento aprovado (" + p.metodo().descricao() + ") em " + DATA_HORA.format(p.aprovadoEm()),
                    "pedido " + p.codigo() + " com status APROVADO", "pagamentos");
        };
    }

    private Etapa etapaEstorno(Pedido p) {
        if (p.foiReembolsado()) {
            return new Etapa("Estorno", StatusEtapa.FALHOU,
                    "Reembolso em " + DATA_HORA.format(p.reembolsadoEm()) + ": " + p.motivoReembolso(),
                    "reembolso do pedido " + p.codigo(), "reembolsos e chargebacks");
        }
        if (p.status() != StatusPagamento.APROVADO) {
            return new Etapa("Estorno", StatusEtapa.NAO_SE_APLICA, "Não se aplica: o pagamento não foi aprovado", null, null);
        }
        return new Etapa("Estorno", StatusEtapa.OK, "Nenhum reembolso ou chargeback registrado",
                "sem registros para o pedido " + p.codigo(), "reembolsos e chargebacks");
    }

    private Etapa etapaLiberacao(Pedido p, Produto produto) {
        if (p.status() != StatusPagamento.APROVADO || p.foiReembolsado()) {
            return new Etapa("Liberação", StatusEtapa.NAO_SE_APLICA, "Não se aplica neste caso", null, null);
        }
        Instant fim = fimDaGarantia(p, produto);
        if (agora().isBefore(fim)) {
            return new Etapa("Liberação", StatusEtapa.PENDENTE,
                    "Em garantia de " + produto.diasGarantia() + " dias; a comissão é liberada em " + DATA_HORA.format(fim),
                    "aprovação em " + DATA_HORA.format(p.aprovadoEm()) + " + " + produto.diasGarantia() + " dias",
                    "regra de garantia do produto");
        }
        return new Etapa("Liberação", StatusEtapa.OK, "Comissão liberada em " + DATA_HORA.format(fim),
                "aprovação em " + DATA_HORA.format(p.aprovadoEm()) + " + " + produto.diasGarantia() + " dias",
                "regra de garantia do produto");
    }

    private Etapa etapaSaque(Pedido p, Produto produto) {
        StatusComissao status = statusComissao(p, produto);
        if (status == StatusComissao.SACADA) {
            Saque saque = base.saqueComPedido(p.codigo()).orElseThrow();
            return new Etapa("Saque", StatusEtapa.OK,
                    "Incluída no saque " + saque.id() + ", pago em " + DATA_HORA.format(saque.pagoEm()),
                    "saque " + saque.id(), "carteira");
        }
        if (status == StatusComissao.DISPONIVEL_PARA_SAQUE) {
            return new Etapa("Saque", StatusEtapa.PENDENTE, "Disponível na carteira, ainda não sacada", null, "carteira");
        }
        return new Etapa("Saque", StatusEtapa.NAO_SE_APLICA, "Não se aplica ainda", null, null);
    }

    private String conclusao(Pedido p, Produto produto, StatusComissao status, BigDecimal valor) {
        String v = "R$ " + valor.toPlainString().replace('.', ',');
        return switch (status) {
            case CANCELADA_POR_REEMBOLSO -> "A venda veio do seu link e foi aprovada, mas o comprador pediu reembolso em "
                    + DATA_HORA.format(p.reembolsadoEm()) + ", dentro da garantia de " + produto.diasGarantia()
                    + " dias. Por isso a comissão de " + v + " foi cancelada.";
            case AGUARDANDO_PAGAMENTO -> "A venda veio do seu link, mas o pagamento ainda não foi confirmado. "
                    + "A comissão de " + v + " só é gerada quando o pagamento for aprovado.";
            case PAGAMENTO_RECUSADO -> "A venda veio do seu link, mas o pagamento foi recusado, então não há comissão.";
            case EM_GARANTIA -> "A venda veio do seu link e foi aprovada. A comissão de " + v
                    + " está em garantia e será liberada em " + DATA_HORA.format(fimDaGarantia(p, produto)) + ".";
            case DISPONIVEL_PARA_SAQUE -> "A comissão de " + v + " já está disponível para saque.";
            case SACADA -> "A comissão de " + v + " já foi paga no saque "
                    + base.saqueComPedido(p.codigo()).map(Saque::id).orElse("") + ".";
            case NAO_COMPROVADA -> "";
        };
    }

    private static String proximoPasso(StatusComissao status) {
        return switch (status) {
            case CANCELADA_POR_REEMBOLSO, SACADA, PAGAMENTO_RECUSADO -> "Nada a fazer: o caso está explicado com evidência.";
            case AGUARDANDO_PAGAMENTO -> "Aguardar a confirmação do pagamento. Se o prazo do boleto vencer, a venda é cancelada.";
            case EM_GARANTIA -> "Aguardar o fim da garantia.";
            case DISPONIVEL_PARA_SAQUE -> "O creator pode solicitar o saque.";
            case NAO_COMPROVADA -> "Use abrirDossie para encaminhar a uma pessoa.";
        };
    }

    private Rastreio naoComprovado(Creator creator, String codigoPedido) {
        Etapa link = new Etapa("Link", StatusEtapa.SEM_EVIDENCIA,
                "Não há clique do seu link associado a este pedido", null, "registro de cliques");
        return new Rastreio(creator.codigo(), codigoPedido, null, null, StatusComissao.NAO_COMPROVADA, false,
                "Não consigo comprovar que este pedido veio do seu link. Sem evidência, não vou afirmar o motivo.",
                List.of(link), proximoPasso(StatusComissao.NAO_COMPROVADA), DATA_HORA.format(agora()));
    }

    // ---- utilitários ----

    private boolean pertenceAo(Creator creator, Pedido p) {
        return p.cliqueId() != null && base.clique(p.cliqueId())
                .map(c -> c.creatorCodigo().equals(creator.codigo()))
                .orElse(false);
    }

    private Creator creatorOuErro(String codigo) {
        return base.creator(codigo)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Creator não encontrado: " + codigo));
    }

    private Produto produtoDo(Pedido p) {
        return base.produto(p.produtoCodigo()).orElseThrow();
    }

    private static BigDecimal comissao(Produto produto) {
        return produto.preco().multiply(produto.percentualComissao())
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    private static Instant fimDaGarantia(Pedido p, Produto produto) {
        return p.aprovadoEm().plus(produto.diasGarantia(), ChronoUnit.DAYS);
    }

    private static long minutosEntre(Instant a, Instant b) {
        return Duration.between(a, b).toMinutes();
    }

    static String mascararEmail(String email) {
        int arroba = email.indexOf('@');
        if (arroba <= 1) {
            return "***" + email.substring(Math.max(arroba, 0));
        }
        return email.charAt(0) + "***" + email.substring(arroba);
    }

    private Instant agora() {
        return clock.instant();
    }
}
