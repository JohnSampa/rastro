package io.github.johnsampa.rastro.dominio;

public enum MetodoPagamento {
    CARTAO("cartão"), PIX("PIX"), BOLETO("boleto");

    private final String descricao;

    MetodoPagamento(String descricao) {
        this.descricao = descricao;
    }

    public String descricao() {
        return descricao;
    }
}
