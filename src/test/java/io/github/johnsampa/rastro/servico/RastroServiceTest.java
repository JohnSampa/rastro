package io.github.johnsampa.rastro.servico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

import io.github.johnsampa.rastro.dados.BaseFicticia;

/** Os casos de demonstração, um por teste. "Agora" fixo: 29/11/2026 12h00 (Brasília). */
class RastroServiceTest {

    private final RastroService rastro = new RastroService(new BaseFicticia(),
            Clock.fixed(Instant.parse("2026-11-29T15:00:00Z"), ZoneOffset.UTC));

    @Test
    void reembolsoDentroDaGarantiaCancelaAComissaoEMostraAEvidencia() {
        Rastreio r = rastro.rastrear("ANA", "RS-1043");

        assertThat(r.comprovado()).isTrue();
        assertThat(r.statusComissao()).isEqualTo(StatusComissao.CANCELADA_POR_REEMBOLSO);
        assertThat(r.valorComissao()).isEqualByComparingTo("38.70");
        assertThat(r.conclusao()).contains("15/11 às 10h03").contains("R$ 38,70");
        assertThat(r.etapas()).extracting(Etapa::nome)
                .containsExactly("Link", "Pedido", "Pagamento", "Estorno", "Liberação", "Saque");
        assertThat(r.etapas().get(0).evidencia()).isEqualTo("clique CLK-501");
        assertThat(r.etapas().get(3).status()).isEqualTo(StatusEtapa.FALHOU);
    }

    @Test
    void boletoNaoCompensadoDeixaAComissaoAguardandoPagamento() {
        Rastreio r = rastro.rastrear("ANA", "RS-1050");

        assertThat(r.statusComissao()).isEqualTo(StatusComissao.AGUARDANDO_PAGAMENTO);
        assertThat(r.etapas().get(2).status()).isEqualTo(StatusEtapa.PENDENTE);
        assertThat(r.etapas().get(2).descricao()).startsWith("Boleto emitido");
    }

    @Test
    void vendaAprovadaHaMenosDeSeteDiasFicaEmGarantia() {
        Rastreio r = rastro.rastrear("ANA", "RS-1047");

        assertThat(r.statusComissao()).isEqualTo(StatusComissao.EM_GARANTIA);
        assertThat(r.conclusao()).contains("01/12 às 21h16");
    }

    @Test
    void comissaoLiberadaESacadaMostraOSaque() {
        Rastreio r = rastro.rastrear("ANA", "RS-1031");

        assertThat(r.statusComissao()).isEqualTo(StatusComissao.SACADA);
        assertThat(r.etapas().get(5).evidencia()).isEqualTo("saque SQ-12");
    }

    @Test
    void pedidoSemCliqueDoCreatorNaoEComprovadoENaoTemExplicacaoInventada() {
        Rastreio r = rastro.rastrear("ANA", "RS-1049");

        assertThat(r.comprovado()).isFalse();
        assertThat(r.statusComissao()).isEqualTo(StatusComissao.NAO_COMPROVADA);
        assertThat(r.produto()).isNull();
        assertThat(r.valorComissao()).isNull();
        assertThat(r.proximoPasso()).contains("abrirDossie");
    }

    @Test
    void creatorNaoVePedidoDeOutroCreatorNemSabeSeEleExiste() {
        Rastreio deOutro = rastro.rastrear("ANA", "RS-1048");
        Rastreio inexistente = rastro.rastrear("ANA", "RS-9999");

        assertThat(deOutro.comprovado()).isFalse();
        assertThat(deOutro.produto()).isNull();
        assertThat(deOutro.conclusao()).isEqualTo(inexistente.conclusao());
    }

    @Test
    void vendasDoCreatorTrazSoAsDeleComEmailMascarado() {
        assertThat(rastro.vendasDoCreator("ANA", 30))
                .extracting(VendaResumo::pedido)
                .containsExactly("RS-1050", "RS-1047", "RS-1043", "RS-1031");
        assertThat(rastro.vendasDoCreator("ANA", 30))
                .extracting(VendaResumo::comprador)
                .allMatch(email -> email.contains("***@"));
    }

    @Test
    void saldoSeparaCadaSituacao() {
        Saldo s = rastro.saldo("ANA");

        assertThat(s.jaSacado()).isEqualByComparingTo("59.40");
        assertThat(s.canceladoPorReembolso()).isEqualByComparingTo("38.70");
        assertThat(s.emGarantia()).isEqualByComparingTo("38.70");
        assertThat(s.aguardandoPagamento()).isEqualByComparingTo("38.70");
        assertThat(s.disponivelParaSaque()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void dossieListaOQueFoiVerificadoEOQueFalta() {
        Dossie d = rastro.abrirDossie("ANA", "Vendi dia 20 e não apareceu nada", null);

        assertThat(d.id()).startsWith("DOS-");
        assertThat(d.oQueJaFoiVerificado()).anyMatch(v -> v.contains("4"));
        assertThat(d.oQueFaltaVerificar()).isNotEmpty();
        assertThat(d.mensagemParaOCreator()).contains("não vou chutar");
    }

    @Test
    void creatorInexistenteEPeriodoInvalidoDaoErro() {
        assertThatThrownBy(() -> rastro.rastrear("ZÉ", "RS-1043")).isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> rastro.vendasDoCreator("ANA", 0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void mascaraEmail() {
        assertThat(RastroService.mascararEmail("joana.lima@email.com")).isEqualTo("j***@email.com");
    }
}
