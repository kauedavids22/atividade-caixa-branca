package revisado;

import java.io.IOException;

/**
 * Indica que um arquivo de dados (estoque.csv ou movimentacoes.txt) contém uma linha malformada
 * relevante para a operação em andamento (colunas faltando, quantidade não numérica ou negativa).
 *
 * É uma IOException para que o chamador trate todos os problemas de arquivo em um único catch,
 * mas a mensagem informa o arquivo e a linha com problema.
 */
public class ArquivoInvalidoException extends IOException {
    private static final long serialVersionUID = 1L;

    public ArquivoInvalidoException(String mensagem) {
        super(mensagem);
    }

    public ArquivoInvalidoException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
