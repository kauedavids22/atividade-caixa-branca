package revisado;

/**
 * Resultado de uma tentativa de registrar uma saída de estoque.
 *
 * Falhas de entrada inválida e falhas de I/O NÃO aparecem aqui: elas são sinalizadas por exceção
 * (IllegalArgumentException e IOException, respectivamente), para que nunca sejam confundidas
 * com uma recusa normal por regra de negócio.
 */
public enum ResultadoSaida {
    /** A saída foi gravada com sucesso em movimentacoes.txt. */
    REGISTRADA,
    /** O código existe, mas a quantidade pedida é maior que o saldo disponível. Nada foi gravado. */
    SALDO_INSUFICIENTE,
    /** O código não consta em estoque.csv. Nada foi gravado. */
    CODIGO_INEXISTENTE
}
