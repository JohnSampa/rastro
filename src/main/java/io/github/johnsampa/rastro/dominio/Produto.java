package io.github.johnsampa.rastro.dominio;

import java.math.BigDecimal;

/** Produto de uma marca, com o percentual de comissão do creator e o prazo de garantia. */
public record Produto(String codigo, String nome, BigDecimal preco, BigDecimal percentualComissao, int diasGarantia) {
}
