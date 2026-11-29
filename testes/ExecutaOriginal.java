import java.io.File;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;

public class ExecutaOriginal {

    static final String[] CASOS = {
        "CQ01", "CQ02", "CQ03", "CQ04", "CQ05", "CQ06", "CQ07", "CQ08", "CQ09", "CQ10", "CQ11",
        "RS01", "RS02", "RS03", "RS04", "RS05", "RS06", "RS07", "RS08", "RS09", "RS10", "RS11"
    };

    /** Remove acentos: toda a saida do programa e ASCII, para nao quebrar em consoles com outra codificacao. */
    static String s(String x) {
        String n = Normalizer.normalize(x, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return n.replaceAll("[^\\x00-\\x7F]", "?");
    }

    // ---------------------------------------------------------------- modo orquestrador
    public static void main(String[] args) throws Exception {
        // Saída sempre em UTF-8, independente do sistema operacional (acentos nos logs)
        System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true, "UTF-8"));
        if (args.length == 2 && args[0].equals("--caso")) {
            executarCaso(args[1]);
            return;
        }

        Path saida = Paths.get("evidencias", "original");
        Files.createDirectories(saida);
        String java = Paths.get(System.getProperty("java.home"), "bin", "java").toString();
        StringBuilder cp = new StringBuilder();
        for (String parte : System.getProperty("java.class.path").split(File.pathSeparator)) {
            if (cp.length() > 0) cp.append(File.pathSeparator);
            cp.append(Paths.get(parte).toAbsolutePath());
        }

        List<String> resumo = new ArrayList<>();
        resumo.add(s("Execução do código ORIGINAL - Java " + System.getProperty("java.version")
                + " - " + System.getProperty("os.name")));
        resumo.add(s("ID    | Situação"));
        resumo.add("------+---------------------------");

        for (String id : CASOS) {
            Path tmp = Files.createTempDirectory("estoque-" + id + "-");
            ProcessBuilder pb = new ProcessBuilder(java, "-cp", cp.toString(), "ExecutaOriginal", "--caso", id);
            pb.directory(tmp.toFile());
            pb.redirectErrorStream(true);
            Process p = pb.start();
            String log = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            p.waitFor();

            StringBuilder limpo = new StringBuilder();
            for (String linha : log.split("\\R")) {
                if (!linha.startsWith("Picked up")) limpo.append(linha).append("\n");
            }
            limpo.append(s("--- Estado após o término da JVM ---") + "\n");
            limpo.append("movimentacoes.txt: ").append(s(descreverMov(tmp.resolve("movimentacoes.txt")))).append("\n");

            Files.write(saida.resolve(id + ".txt"), limpo.toString().getBytes(StandardCharsets.UTF_8));

            String situacao = "(sem situacao)";
            for (String linha : limpo.toString().split("\\R")) {
                if (linha.startsWith("SITUACAO: ")) situacao = linha.substring("SITUACAO: ".length());
            }
            resumo.add(String.format("%-5s | %s", id, situacao));
            System.out.println(String.format("%-5s | %s", id, situacao));
        }
        Files.write(saida.resolve("resumo.txt"), resumo, StandardCharsets.UTF_8);
        System.out.println("\nLogs gravados em " + saida.toAbsolutePath());
    }

    static String descreverMov(Path mov) throws Exception {
        File f = mov.toFile();
        if (!f.exists()) return "não existe";
        if (f.isDirectory()) return "é uma pasta";
        String conteudo = new String(Files.readAllBytes(mov), StandardCharsets.UTF_8);
        return f.length() + " bytes, conteúdo = [" + conteudo.replace("\n", "\\n") + "]";
    }

    // ---------------------------------------------------------------- modo caso único
    static Object chamar(Callable<Object> c) {
        try {
            return c.call();
        } catch (Throwable t) {
            return t;
        }
    }

    static String texto(Object r) {
        if (r instanceof Throwable) {
            Throwable t = (Throwable) r;
            return "lançou " + t.getClass().getName() + (t.getMessage() != null ? ": " + t.getMessage() : "");
        }
        return "retornou " + r;
    }

    static void estoque(String... linhas) throws Exception {
        Files.write(Paths.get("estoque.csv"), Arrays.asList(linhas), StandardCharsets.UTF_8);
    }

    static void estoqueE1() throws Exception {
        estoque("A001;10", "B002;0", "C003;5");
    }

    static String lerMov() throws Exception {
        Path mov = Paths.get("movimentacoes.txt");
        if (!Files.exists(mov)) return "arquivo não existe";
        if (Files.isDirectory(mov)) return "é uma pasta";
        return "[" + new String(Files.readAllBytes(mov), StandardCharsets.UTF_8).replace("\n", "\\n") + "]";
    }

    static void relatorio(String id, String esperado, String observado, Boolean ok) {
        System.out.println("CASO: " + id);
        System.out.println(s("RESULTADO_ESPERADO: " + esperado));
        System.out.println(s("RESULTADO_OBSERVADO: " + observado));
        System.out.println("SITUACAO: " + (ok == null ? "NAO EXECUTAVEL no original (requer test double)"
                                                      : (ok ? "PASSOU" : "FALHOU")));
    }

    static void executarCaso(String id) throws Exception {
        EstoqueArquivo e = new EstoqueArquivo();
        Object r;
        final String semTratamento = "Erro tratado de forma controlada (sem ArrayIndexOutOfBoundsException "
                + "nem NumberFormatException vazando do método)";
        final String rejeitar = "Entrada inválida rejeitada (retorno false ou exceção)";

        switch (id) {
            case "CQ01":
                estoqueE1();
                r = chamar(() -> e.consultarQuantidade("A001"));
                relatorio(id, "retorna 10", texto(r), Integer.valueOf(10).equals(r));
                break;
            case "CQ02":
                estoqueE1();
                r = chamar(() -> e.consultarQuantidade("C003"));
                relatorio(id, "retorna 5", texto(r), Integer.valueOf(5).equals(r));
                break;
            case "CQ03":
                estoqueE1();
                r = chamar(() -> e.consultarQuantidade("B002"));
                relatorio(id, "retorna 0", texto(r), Integer.valueOf(0).equals(r));
                break;
            case "CQ04":
                estoqueE1();
                r = chamar(() -> e.consultarQuantidade("Z999"));
                relatorio(id, "retorna 0", texto(r), Integer.valueOf(0).equals(r));
                break;
            case "CQ05":
                estoque();
                r = chamar(() -> e.consultarQuantidade("A001"));
                relatorio(id, "retorna 0 (arquivo vazio)", texto(r), Integer.valueOf(0).equals(r));
                break;
            case "CQ06":
                r = chamar(() -> e.consultarQuantidade("A001"));
                relatorio(id, "Falha sinalizada (exceção ou erro explícito), sem retornar 0 silencioso",
                        texto(r) + " (estoque.csv não existe)", r instanceof Throwable);
                break;
            case "CQ07":
                relatorio(id, "Falha de leitura sinalizada", "não executado", null);
                break;
            case "CQ08":
                estoque("D004");
                r = chamar(() -> e.consultarQuantidade("D004"));
                relatorio(id, semTratamento, texto(r),
                        !(r instanceof ArrayIndexOutOfBoundsException) && !(r instanceof NumberFormatException));
                break;
            case "CQ09":
                estoque("E005;abc");
                r = chamar(() -> e.consultarQuantidade("E005"));
                relatorio(id, semTratamento, texto(r),
                        !(r instanceof ArrayIndexOutOfBoundsException) && !(r instanceof NumberFormatException));
                break;
            case "CQ10":
                estoque("LIXO", "A001;10");
                r = chamar(() -> e.consultarQuantidade("A001"));
                relatorio(id, "retorna 10 (linha malformada que não coincide é ignorada)", texto(r),
                        Integer.valueOf(10).equals(r));
                break;
            case "CQ11":
                estoqueE1();
                r = chamar(() -> e.consultarQuantidade(null));
                relatorio(id, "Entrada nula rejeitada (exceção ou erro explícito)", texto(r), r instanceof Throwable);
                break;

            case "RS01":
                estoqueE1();
                r = chamar(() -> e.registrarSaida("A001", 3));
                {
                    String mov = lerMov();
                    boolean ok = Boolean.TRUE.equals(r) && mov.contains("A001;3")
                            && "A001".equals(e.getUltimaMovimentacao());
                    relatorio(id, "retorna true; movimentacoes.txt contém A001;3; getUltimaMovimentacao() = A001",
                            texto(r) + "; movimentacoes.txt (lido na mesma JVM) = " + mov
                                    + "; getUltimaMovimentacao() = " + e.getUltimaMovimentacao(), ok);
                }
                break;
            case "RS02":
                estoqueE1();
                r = chamar(() -> e.registrarSaida("A001", 10));
                {
                    String mov = lerMov();
                    boolean ok = Boolean.TRUE.equals(r) && mov.contains("A001;10");
                    relatorio(id, "retorna true; movimentacoes.txt contém A001;10",
                            texto(r) + "; movimentacoes.txt (lido na mesma JVM) = " + mov, ok);
                }
                break;
            case "RS03":
                estoqueE1();
                r = chamar(() -> e.registrarSaida("A001", 11));
                {
                    String mov = lerMov();
                    boolean ok = Boolean.FALSE.equals(r) && mov.equals("arquivo não existe");
                    relatorio(id, "retorna false; nada gravado", texto(r) + "; movimentacoes.txt = " + mov, ok);
                }
                break;
            case "RS04":
                estoqueE1();
                r = chamar(() -> e.registrarSaida("Z999", 1));
                relatorio(id, "retorna false", texto(r), Boolean.FALSE.equals(r));
                break;
            case "RS05":
                estoqueE1();
                r = chamar(() -> e.registrarSaida("A001", 0));
                relatorio(id, rejeitar, texto(r), Boolean.FALSE.equals(r) || r instanceof Throwable);
                break;
            case "RS06":
                estoqueE1();
                r = chamar(() -> e.registrarSaida("A001", -5));
                relatorio(id, rejeitar, texto(r), Boolean.FALSE.equals(r) || r instanceof Throwable);
                break;
            case "RS07":
                estoqueE1();
                r = chamar(() -> e.registrarSaida(null, 0));
                relatorio(id, rejeitar, texto(r), Boolean.FALSE.equals(r) || r instanceof Throwable);
                break;
            case "RS08":
                estoqueE1();
                Files.createDirectory(Paths.get("movimentacoes.txt"));
                r = chamar(() -> e.registrarSaida("A001", 3));
                relatorio(id, "Falha de I/O sinalizada (exceção), distinguível de saldo insuficiente",
                        texto(r) + " (movimentacoes.txt é uma pasta)", r instanceof Throwable);
                break;
            case "RS09":
                relatorio(id, "Falha de escrita sinalizada", "não executado", null);
                break;
            case "RS10":
                r = chamar(() -> e.registrarSaida("A001", 1));
                relatorio(id, "Erro de leitura sinalizado (exceção), distinguível de saldo insuficiente",
                        texto(r) + " (estoque.csv não existe)", r instanceof Throwable);
                break;
            case "RS11":
                estoqueE1();
                Object r1 = chamar(() -> e.registrarSaida("A001", 6));
                Object r2 = chamar(() -> e.registrarSaida("A001", 6));
                relatorio(id, "1a chamada true; 2a chamada false (saldo restante 4)",
                        "1a chamada " + texto(r1) + "; 2a chamada " + texto(r2),
                        Boolean.TRUE.equals(r1) && Boolean.FALSE.equals(r2));
                break;
            default:
                System.out.println("Caso desconhecido: " + id);
        }
    }
}
