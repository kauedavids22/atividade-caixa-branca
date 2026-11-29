package revisado;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Writer;

/**
 * Acesso aos arquivos usados pelo controle de estoque.
 *
 * Esta interface separa a regra de negócio (EstoqueArquivo) do acesso ao disco. Em produção usa-se
 * ArquivosEmDisco; nos testes pode-se usar uma implementação falsa (test double) que simula falhas
 * de leitura e escrita difíceis de provocar com arquivos reais.
 */
public interface ArquivosEstoque {

    /**
     * Abre o arquivo de estoque (linhas no formato codigo;quantidade) para leitura.
     *
     * @throws java.nio.file.NoSuchFileException se o arquivo não existir
     * @throws IOException em qualquer outra falha de abertura
     */
    BufferedReader abrirEstoque() throws IOException;

    /**
     * Abre o arquivo de movimentações (linhas codigo;quantidade) para leitura.
     *
     * @throws java.nio.file.NoSuchFileException se ainda não houver nenhuma movimentação gravada
     * @throws IOException em qualquer outra falha de abertura
     */
    BufferedReader abrirMovimentacoesParaLeitura() throws IOException;

    /**
     * Abre o arquivo de movimentações para acrescentar linhas ao final (criando-o se necessário).
     * Quem recebe o Writer é responsável por fechá-lo, o que garante a gravação dos dados.
     *
     * @throws IOException se não for possível abrir o arquivo para escrita
     */
    Writer abrirMovimentacoesParaEscrita() throws IOException;
}
