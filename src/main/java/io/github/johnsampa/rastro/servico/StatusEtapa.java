package io.github.johnsampa.rastro.servico;

/** Resultado de cada etapa da cadeia da venda. */
public enum StatusEtapa {
    /** Aconteceu, e há evidência. */
    OK,
    /** Ainda não aconteceu (ex.: boleto não compensado, garantia em andamento). */
    PENDENTE,
    /** Aconteceu algo que interrompeu a comissão (ex.: reembolso, pagamento recusado). */
    FALHOU,
    /** Não há dado que comprove a etapa. O agente não pode afirmar nada sobre ela. */
    SEM_EVIDENCIA,
    /** A etapa não se aplica a este caso. */
    NAO_SE_APLICA
}
