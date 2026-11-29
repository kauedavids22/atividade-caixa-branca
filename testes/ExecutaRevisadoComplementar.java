import revisado.ArquivoInvalidoException;
import revisado.ArquivosEstoque;
import revisado.ResultadoSaida;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Executor complementar: cada caso usa arquivos temporários ou um test double. */
public class ExecutaRevisadoComplementar {
    interface Acao { Object executar() throws Exception; }
    static Object capturar(Acao acao) {
        try { return acao.executar(); } catch (Exception e) { return e; }
    }
    static String texto(Object r) {
        return r instanceof Exception e ? e.getClass().getSimpleName() + ": " + e.getMessage() : String.valueOf(r);
    }
    static void verificar(boolean ok, String mensagem) { if (!ok) throw new AssertionError(mensagem); }
    static String saldo(revisado.EstoqueArquivo e, String c) throws IOException {
        OptionalInt s = e.consultarQuantidade(c);
        return s.isPresent() ? String.valueOf(s.getAsInt()) : "ausente";
    }
    static void gravar(Path p, String... linhas) throws IOException { Files.write(p, Arrays.asList(linhas), StandardCharsets.UTF_8); }
    static class FalhaSimulada implements ArquivosEstoque {
        final boolean falhaLeitura;
        boolean abriuEscrita, chamouWrite;
        FalhaSimulada(boolean falhaLeitura) { this.falhaLeitura = falhaLeitura; }
        public BufferedReader abrirEstoque() {
            if (!falhaLeitura) return new BufferedReader(new StringReader("A001;10\n"));
            return new BufferedReader(new StringReader("")) {
                @Override public String readLine() throws IOException { throw new IOException("falha simulada em readLine"); }
            };
        }
        public BufferedReader abrirMovimentacoesParaLeitura() throws IOException { throw new NoSuchFileException("movimentacoes.txt"); }
        public Writer abrirMovimentacoesParaEscrita() {
            abriuEscrita = true;
            return new Writer() {
                public void write(char[] c, int off, int len) throws IOException { chamouWrite = true; throw new IOException("falha simulada em write"); }
                public void flush() {}
                public void close() {}
            };
        }
    }
    record Resultado(String esperado, String observado, boolean ok) {}
    static Resultado executar(String id, Path dir) throws Exception {
        Path estoque = dir.resolve("estoque.csv"), mov = dir.resolve("movimentacoes.txt");
        revisado.EstoqueArquivo e = new revisado.EstoqueArquivo(estoque, mov);
        if (!Set.of("CQ05","CQ06","CQ07","CQ08","CQ09","CQ10","RS09","RS10").contains(id))
            gravar(estoque,"A001;10","B002;0","C003;5");
        Object r; String esperado;
        switch (id) {
            case "CQ01": case "CQ02": case "CQ03": case "CQ04": case "CQ05": case "CQ10": {
                if (id.equals("CQ05")) gravar(estoque);
                if (id.equals("CQ10")) gravar(estoque,"LIXO","A001;10");
                String codigo = switch (id) { case "CQ02" -> "C003"; case "CQ03" -> "B002"; case "CQ04" -> "Z999"; default -> "A001"; };
                esperado = switch (id) { case "CQ02" -> "5"; case "CQ03" -> "0"; case "CQ04", "CQ05" -> "ausente"; default -> "10"; };
                r = capturar(() -> saldo(e,codigo));
                return new Resultado(esperado,texto(r),esperado.equals(r));
            }
            case "CQ06": r = capturar(() -> e.consultarQuantidade("A001")); return new Resultado("NoSuchFileException",texto(r),r instanceof NoSuchFileException);
            case "CQ07": {
                FalhaSimulada d = new FalhaSimulada(true);
                var sim = new revisado.EstoqueArquivo(d);
                r = capturar(() -> sim.consultarQuantidade("A001"));
                return new Resultado("IOException em readLine",texto(r),r instanceof IOException ex && "falha simulada em readLine".equals(ex.getMessage()));
            }
            case "CQ08": case "CQ09": {
                String codigo = id.equals("CQ08") ? "D004" : "E005";
                gravar(estoque,id.equals("CQ08") ? "D004" : "E005;abc");
                r = capturar(() -> e.consultarQuantidade(codigo));
                return new Resultado("ArquivoInvalidoException",texto(r),r instanceof ArquivoInvalidoException);
            }
            case "CQ11": r = capturar(() -> e.consultarQuantidade(null)); return new Resultado("IllegalArgumentException",texto(r),r instanceof IllegalArgumentException);
            case "RS01": case "RS02": {
                int q = id.equals("RS01") ? 3 : 10;
                r = capturar(() -> e.registrarSaida("A001",q));
                List<String> linhas = Files.exists(mov) ? Files.readAllLines(mov) : List.of();
                Object s = capturar(() -> saldo(e,"A001"));
                var ultima = e.getUltimaMovimentacao();
                return new Resultado("REGISTRADA; histórico A001;"+q+"; saldo "+(10-q)+"; última A001",texto(r)+"; histórico "+linhas+"; saldo "+texto(s)+"; última "+ultima,
                    r == ResultadoSaida.REGISTRADA && linhas.equals(List.of("A001;"+q)) && String.valueOf(10-q).equals(s) && ultima.equals(Optional.of("A001")));
            }
            case "RS03": case "RS04": {
                boolean falta = id.equals("RS03");
                r = capturar(() -> e.registrarSaida(falta ? "A001" : "Z999", falta ? 11 : 1));
                var alvo = falta ? ResultadoSaida.SALDO_INSUFICIENTE : ResultadoSaida.CODIGO_INEXISTENTE;
                boolean semArquivo = !Files.exists(mov);
                return new Resultado(alvo+"; sem arquivo de movimentações",texto(r)+"; sem arquivo="+semArquivo,r==alvo && semArquivo && e.getUltimaMovimentacao().isEmpty());
            }
            case "RS05": case "RS06": case "RS07": {
                String codigo = id.equals("RS07") ? null : "A001";
                int q = id.equals("RS06") ? -5 : 0;
                r = capturar(() -> e.registrarSaida(codigo,q));
                boolean semArquivo = !Files.exists(mov);
                return new Resultado("IllegalArgumentException; sem arquivo",texto(r)+"; sem arquivo="+semArquivo,r instanceof IllegalArgumentException && semArquivo && e.getUltimaMovimentacao().isEmpty());
            }
            case "RS08": {
                Files.createDirectory(mov);
                r = capturar(() -> e.registrarSaida("A001",3));
                return new Resultado("IOException; última vazia",texto(r)+"; última="+e.getUltimaMovimentacao(),r instanceof IOException && e.getUltimaMovimentacao().isEmpty());
            }
            case "RS09": {
                FalhaSimulada d = new FalhaSimulada(false);
                var sim = new revisado.EstoqueArquivo(d);
                r = capturar(() -> sim.registrarSaida("A001",3));
                return new Resultado("IOException em write; última vazia",texto(r)+"; write="+d.chamouWrite+"; última="+sim.getUltimaMovimentacao(),r instanceof IOException ex && "falha simulada em write".equals(ex.getMessage()) && d.abriuEscrita && d.chamouWrite && sim.getUltimaMovimentacao().isEmpty());
            }
            case "RS10": r = capturar(() -> e.registrarSaida("A001",1)); return new Resultado("NoSuchFileException; sem arquivo",texto(r),r instanceof NoSuchFileException && !Files.exists(mov));
            case "RS11": {
                Object r1 = capturar(() -> e.registrarSaida("A001",6));
                Object r2 = capturar(() -> e.registrarSaida("A001",6));
                Object s = capturar(() -> saldo(e,"A001"));
                List<String> linhas = Files.exists(mov) ? Files.readAllLines(mov) : List.of();
                return new Resultado("REGISTRADA; SALDO_INSUFICIENTE; saldo 4; apenas A001;6",texto(r1)+"; "+texto(r2)+"; saldo "+texto(s)+"; histórico "+linhas,r1==ResultadoSaida.REGISTRADA && r2==ResultadoSaida.SALDO_INSUFICIENTE && "4".equals(s) && linhas.equals(List.of("A001;6")));
            }
            default: throw new IllegalArgumentException(id);
        }
    }
    public static void main(String[] args) throws Exception {
        Path saida = Path.of("evidencias","revisado-complementar"); Files.createDirectories(saida);
        List<String> resumo = new ArrayList<>();
        resumo.add("Execução complementar - Java "+System.getProperty("java.version")+" - "+System.getProperty("os.name"));
        int falhas = 0;
        for (String prefixo : List.of("CQ","RS")) for (int i=1;i<=11;i++) {
            String id = String.format("%s%02d",prefixo,i); Path dir = Files.createTempDirectory("revisado-"+id);
            Resultado r;
            try { r=executar(id,dir); } catch (Exception | AssertionError ex) { r=new Resultado("execução sem falha do executor",texto(ex),false); }
            finally { try (var caminhos=Files.walk(dir)) { for (Path p : caminhos.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(p); } }
            String status=r.ok()?"PASSOU":"FALHOU"; if (!r.ok()) falhas++;
            Files.writeString(saida.resolve(id+".txt"),"CASO: "+id+"\nRESULTADO_ESPERADO: "+r.esperado()+"\nRESULTADO_OBSERVADO: "+r.observado()+"\nSITUACAO: "+status+"\n",StandardCharsets.UTF_8);
            resumo.add(id+" | "+status); System.out.println(id+" | "+status);
        }
        Files.write(saida.resolve("resumo.txt"),resumo,StandardCharsets.UTF_8);
        if (falhas>0) System.exit(1);
    }
}
