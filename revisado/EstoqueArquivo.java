package revisado;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Writer;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Controle de estoque baseado em arquivos de texto (versão revisada).
 *
 * <p>Arquivos utilizados (codificação UTF-8):
 * <ul>
 *   <li><b>estoque.csv</b>: quantidade inicial de cada item, uma linha por item no formato
 *       {@code codigo;quantidade}. Este arquivo nunca é alterado por esta classe.</li>
 *   <li><b>movimentacoes.txt</b>: histórico das saídas registradas, no formato
 *       {@code codigo;quantidade}, uma por linha.</li>
 * </ul>
 *
 * <p><b>Saldo disponível</b> de um código = quantidade em estoque.csv menos a soma das saídas já
 * registradas em movimentacoes.txt para esse código. É o saldo que limita novas saídas.
 *
 * <p><b>Tratamento de falhas</b>:
 * <ul>
 *   <li>Entrada inválida (código nulo/vazio/com ';' ou quebra de linha, quantidade menor ou igual
 *       a zero): {@link IllegalArgumentException}.</li>
 *   <li>Falha de leitura/escrita, arquivo ausente ou linha malformada relevante: {@link IOException}
 *       (linha malformada: {@link ArquivoInvalidoException}).</li>
 *   <li>Recusa por regra de negócio (código inexistente ou saldo insuficiente): valor de
 *       {@link ResultadoSaida}, nunca exceção.</li>
 * </ul>
 *
 * <p><b>Limitação</b>: os métodos são {@code synchronized}, o que protege apenas o uso concorrente
 * de uma mesma instância. Não há bloqueio entre instâncias ou processos diferentes que usem os
 * mesmos arquivos.
 */
public class EstoqueArquivo {

    private static final String NOME_ESTOQUE = "estoque.csv";
    private static final String NOME_MOVIMENTACOES = "movimentacoes.txt";

    private final ArquivosEstoque arquivos;
    /** Código da última saída gravada com sucesso; null enquanto nenhuma tiver sido registrada. */
    private String ultimaMovimentacao;

    /** Usa estoque.csv e movimentacoes.txt na pasta de execução. */
    public EstoqueArquivo() {
        this(Paths.get(NOME_ESTOQUE), Paths.get(NOME_MOVIMENTACOES));
    }

    /**
     * @param estoque caminho do estoque.csv
     * @param movimentacoes caminho do movimentacoes.txt
     */
    public EstoqueArquivo(Path estoque, Path movimentacoes) {
        this(new ArquivosEmDisco(estoque, movimentacoes));
    }

    /** Permite injetar outra origem de arquivos (por exemplo, um test double). */
    public EstoqueArquivo(ArquivosEstoque arquivos) {
        this.arquivos = Objects.requireNonNull(arquivos, "arquivos");
    }

    /**
     * Consulta o saldo disponível de um item.
     *
     * @param codigo código do item (não pode ser nulo, vazio, nem conter ';' ou quebra de linha)
     * @return o saldo disponível, ou {@link OptionalInt#empty()} se o código não existir em estoque.csv
     * @throws IllegalArgumentException se o código for inválido
     * @throws IOException se um arquivo não puder ser lido (inclui NoSuchFileException para
     *         estoque.csv ausente) ou se houver linha malformada para o código consultado
     */
    public synchronized OptionalInt consultarQuantidade(String codigo) throws IOException {
        String chave = validarCodigo(codigo);
        OptionalInt base = lerQuantidadeBase(chave);
        if (!base.isPresent()) {
            return OptionalInt.empty();
        }
        return OptionalInt.of(base.getAsInt() - somarSaidas(chave));
    }

    /**
     * Registra uma saída de estoque, se houver saldo suficiente.
     *
     * <p>O arquivo de movimentações é fechado (e portanto gravado) antes de o método retornar
     * {@link ResultadoSaida#REGISTRADA}. Se a gravação falhar, a exceção é propagada e o estado
     * interno ({@link #getUltimaMovimentacao()}) não é alterado.
     *
     * @param codigo código do item (mesmas regras de {@link #consultarQuantidade(String)})
     * @param quantidade quantidade a retirar; deve ser maior que zero
     * @return REGISTRADA, SALDO_INSUFICIENTE ou CODIGO_INEXISTENTE
     * @throws IllegalArgumentException se o código ou a quantidade forem inválidos
     * @throws IOException se houver falha de leitura ou de escrita nos arquivos
     */
    public synchronized ResultadoSaida registrarSaida(String codigo, int quantidade) throws IOException {
        String chave = validarCodigo(codigo);
        if (quantidade <= 0) {
            throw new IllegalArgumentException("A quantidade deve ser maior que zero: " + quantidade);
        }

        OptionalInt saldo = consultarQuantidade(chave);
        if (!saldo.isPresent()) {
            return ResultadoSaida.CODIGO_INEXISTENTE;
        }
        if (quantidade > saldo.getAsInt()) {
            return ResultadoSaida.SALDO_INSUFICIENTE;
        }

        // try-with-resources: o Writer é fechado (e esvaziado) mesmo em caso de exceção.
        try (Writer escrita = arquivos.abrirMovimentacoesParaEscrita()) {
            escrita.write(chave + ";" + quantidade + System.lineSeparator());
        }
        // Só chega aqui se a gravação foi concluída.
        ultimaMovimentacao = chave;
        return ResultadoSaida.REGISTRADA;
    }

    /** @return o código da última saída gravada com sucesso, ou vazio se nenhuma foi registrada */
    public synchronized Optional<String> getUltimaMovimentacao() {
        return Optional.ofNullable(ultimaMovimentacao);
    }

    // ------------------------------------------------------------------ métodos auxiliares

    /** Valida o código e devolve-o sem espaços nas pontas. */
    private static String validarCodigo(String codigo) {
        if (codigo == null || codigo.trim().isEmpty()) {
            throw new IllegalArgumentException("O código não pode ser nulo nem vazio.");
        }
        String limpo = codigo.trim();
        // Esses caracteres alterariam o formato dos arquivos (injeção de colunas ou linhas).
        if (limpo.indexOf(';') >= 0 || limpo.indexOf('\n') >= 0 || limpo.indexOf('\r') >= 0) {
            throw new IllegalArgumentException("O código não pode conter ';' nem quebra de linha.");
        }
        return limpo;
    }

    /** Lê em estoque.csv a quantidade inicial do código, ou vazio se ele não constar. */
    private OptionalInt lerQuantidadeBase(String codigo) throws IOException {
        try (BufferedReader leitor = arquivos.abrirEstoque()) {
            String linha;
            int numeroLinha = 0;
            while ((linha = leitor.readLine()) != null) {
                numeroLinha++;
                String[] colunas = linha.split(";", -1);
                // Linhas de outros códigos (inclusive malformadas) são ignoradas, como no original.
                if (colunas[0].trim().equals(codigo)) {
                    return OptionalInt.of(lerQuantidade(colunas, NOME_ESTOQUE, numeroLinha));
                }
            }
        }
        return OptionalInt.empty();
    }

    /** Soma as saídas já registradas para o código; 0 se movimentacoes.txt ainda não existir. */
    private int somarSaidas(String codigo) throws IOException {
        int total = 0;
        try (BufferedReader leitor = arquivos.abrirMovimentacoesParaLeitura()) {
            String linha;
            int numeroLinha = 0;
            while ((linha = leitor.readLine()) != null) {
                numeroLinha++;
                String[] colunas = linha.split(";", -1);
                if (colunas[0].trim().equals(codigo)) {
                    total += lerQuantidade(colunas, NOME_MOVIMENTACOES, numeroLinha);
                }
            }
        } catch (NoSuchFileException e) {
            // Situação normal: ainda não há nenhuma saída registrada.
            return 0;
        }
        return total;
    }

    /** Converte a coluna de quantidade, informando arquivo e linha em caso de problema. */
    private static int lerQuantidade(String[] colunas, String arquivo, int numeroLinha)
            throws ArquivoInvalidoException {
        String onde = arquivo + ", linha " + numeroLinha + ": ";
        if (colunas.length < 2) {
            throw new ArquivoInvalidoException(onde + "faltam colunas (esperado codigo;quantidade).");
        }
        int quantidade;
        try {
            quantidade = Integer.parseInt(colunas[1].trim());
        } catch (NumberFormatException e) {
            throw new ArquivoInvalidoException(onde + "quantidade não numérica: '" + colunas[1] + "'.", e);
        }
        if (quantidade < 0) {
            throw new ArquivoInvalidoException(onde + "quantidade negativa: " + quantidade + ".");
        }
        return quantidade;
    }
}
