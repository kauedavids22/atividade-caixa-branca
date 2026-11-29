package revisado;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Objects;

/** Implementação de ArquivosEstoque que usa arquivos reais em disco, sempre em UTF-8. */
public final class ArquivosEmDisco implements ArquivosEstoque {

    private final Path estoque;
    private final Path movimentacoes;

    /**
     * @param estoque caminho do estoque.csv
     * @param movimentacoes caminho do movimentacoes.txt
     */
    public ArquivosEmDisco(Path estoque, Path movimentacoes) {
        this.estoque = Objects.requireNonNull(estoque, "estoque");
        this.movimentacoes = Objects.requireNonNull(movimentacoes, "movimentacoes");
    }

    @Override
    public BufferedReader abrirEstoque() throws IOException {
        return Files.newBufferedReader(estoque, StandardCharsets.UTF_8);
    }

    @Override
    public BufferedReader abrirMovimentacoesParaLeitura() throws IOException {
        return Files.newBufferedReader(movimentacoes, StandardCharsets.UTF_8);
    }

    @Override
    public Writer abrirMovimentacoesParaEscrita() throws IOException {
        return Files.newBufferedWriter(movimentacoes, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }
}
