package io.github.johnsampa.rastro.dominio;

import java.time.Instant;

/** Clique registrado no link de um creator. É a evidência de que a venda veio dele. */
public record Clique(String id, String creatorCodigo, String produtoCodigo, Instant quando) {
}
