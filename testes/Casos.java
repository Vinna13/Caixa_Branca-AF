import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.stream.Stream;

/**
 * Casos de teste CT01..CT24 da atividade de caixa branca.
 *
 * O MESMO arquivo é compilado contra original/ e contra revisado/ (as duas
 * classes se chamam EstoqueArquivo). Assim, o "resultado esperado" é idêntico
 * nas duas execuções e a comparação antes/depois é direta.
 *
 * Os testes trabalham com estoque.csv e movimentacoes.txt do DIRETÓRIO ATUAL
 * (o script executar_testes usa testes/area_de_teste/). Cada caso roda em uma
 * JVM própria (ver ExecutarTestes) porque o original vaza arquivos abertos.
 */
public class Casos {

    // ------------------------------------------------------------ infraestrutura

    public interface Corpo {
        Resultado executar() throws Throwable;
    }

    public static final class Resultado {
        public final String situacao; // PASSOU | FALHOU | NAO_EXECUTADO | PULADO
        public final String esperado;
        public final String observado;

        Resultado(String situacao, String esperado, String observado) {
            this.situacao = situacao;
            this.esperado = esperado;
            this.observado = observado;
        }
    }

    public static final class Caso {
        public final String id;
        public final String metodo;
        public final String descricao;
        public final Corpo corpo;

        Caso(String id, String metodo, String descricao, Corpo corpo) {
            this.id = id;
            this.metodo = metodo;
            this.descricao = descricao;
            this.corpo = corpo;
        }
    }

    static Resultado verificar(String esperado, String observado) {
        return new Resultado(esperado.equals(observado) ? "PASSOU" : "FALHOU", esperado, observado);
    }

    static Resultado verificar(boolean ok, String esperado, String observado) {
        return new Resultado(ok ? "PASSOU" : "FALHOU", esperado, observado);
    }

    static Resultado naoExecutado(String esperado, String motivo) {
        return new Resultado("NAO_EXECUTADO", esperado, motivo);
    }

    static Resultado pulado(String esperado, String motivo) {
        return new Resultado("PULADO", esperado, motivo);
    }

    /** Executa a chamada e descreve o resultado: valor devolvido ou "exceção NomeDaClasse". */
    static String chamar(Callable<?> chamada) {
        try {
            return String.valueOf(chamada.call());
        } catch (Throwable t) {
            return "exceção " + t.getClass().getSimpleName();
        }
    }

    static void limpar() throws IOException {
        Files.deleteIfExists(Paths.get("estoque.csv"));
        Files.deleteIfExists(Paths.get("movimentacoes.txt")); // arquivo, link ou diretório vazio
    }

    static void escrever(String nome, String conteudo) throws IOException {
        Files.write(Paths.get(nome), conteudo.getBytes(StandardCharsets.UTF_8));
    }

    /** Lê o arquivo normalizando CRLF para LF (para o teste não depender do sistema operacional). */
    static String ler(String nome) throws IOException {
        Path p = Paths.get(nome);
        if (!Files.exists(p)) {
            return "<inexistente>";
        }
        return new String(Files.readAllBytes(p), StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    static String q(String texto) {
        return "\"" + texto.replace("\n", "\\n") + "\"";
    }

    static String repetir(char c, int vezes) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < vezes; i++) {
            sb.append(c);
        }
        return sb.toString();
    }

    static long contarDescritores(Path pasta) throws IOException {
        try (Stream<Path> s = Files.list(pasta)) {
            return s.count();
        }
    }

    private static void add(List<Caso> lista, String id, String metodo, String descricao, Corpo corpo) {
        lista.add(new Caso(id, metodo, descricao, corpo));
    }

    // ------------------------------------------------------------------- casos

    public static List<Caso> todos() {
        List<Caso> c = new ArrayList<>();
        final String CQ = "consultarQuantidade";
        final String RS = "registrarSaida";
        final String EX_ESTOQUE = "exceção EstoqueException";
        final String EX_ARG = "exceção IllegalArgumentException";

        // ---- consultarQuantidade -------------------------------------------------

        add(c, "CT01", CQ, "C1: estoque.csv existe e está vazio (EOF imediato)", () -> {
            limpar();
            escrever("estoque.csv", "");
            EstoqueArquivo e = new EstoqueArquivo();
            return verificar("0", chamar(() -> e.consultarQuantidade("A001")));
        });

        add(c, "CT02", CQ, "C4: código encontrado na 1ª linha (break)", () -> {
            limpar();
            escrever("estoque.csv", "A001;10\n");
            EstoqueArquivo e = new EstoqueArquivo();
            return verificar("10", chamar(() -> e.consultarQuantidade("A001")));
        });

        add(c, "CT03", CQ, "C5: código encontrado na 2ª linha (uma volta do laço)", () -> {
            limpar();
            escrever("estoque.csv", "A001;10\nB002;25\n");
            EstoqueArquivo e = new EstoqueArquivo();
            return verificar("25", chamar(() -> e.consultarQuantidade("B002")));
        });

        add(c, "CT04", CQ, "C1+C5: código inexistente (laço percorre tudo e sai por EOF)", () -> {
            limpar();
            escrever("estoque.csv", "A001;10\nB002;25\n");
            EstoqueArquivo e = new EstoqueArquivo();
            return verificar("0", chamar(() -> e.consultarQuantidade("Z999")));
        });

        add(c, "CT05", CQ, "C2: estoque.csv inexistente (FileNotFoundException)", () -> {
            limpar();
            EstoqueArquivo e = new EstoqueArquivo();
            return verificar(EX_ESTOQUE, chamar(() -> e.consultarQuantidade("A001")));
        });

        add(c, "CT06", CQ, "C3: IOException durante readLine (leitor falso)", () -> {
            boolean temGancho;
            try {
                EstoqueArquivo.class.getDeclaredMethod("abrirLeitor");
                temGancho = true;
            } catch (NoSuchMethodException ex) {
                temGancho = false;
            }
            if (!temGancho) {
                return naoExecutado(EX_ESTOQUE, "caminho C3 não executável no original: FileReader/BufferedReader "
                        + "são criados dentro do método, com caminho fixo; não há como injetar um leitor que falhe");
            }
            limpar();
            escrever("estoque.csv", "A001;10\n");
            // Sem @Override de propósito: o mesmo fonte compila contra o original (onde o método não existe).
            EstoqueArquivo e = new EstoqueArquivo() {
                protected BufferedReader abrirLeitor() throws IOException {
                    return new BufferedReader(new Reader() {
                        @Override
                        public int read(char[] buf, int off, int len) throws IOException {
                            throw new IOException("falha simulada de leitura");
                        }

                        @Override
                        public void close() {
                        }
                    });
                }
            };
            return verificar(EX_ESTOQUE, chamar(() -> e.consultarQuantidade("A001")));
        });

        add(c, "CT07", CQ, "linha sem ';' ('A001'): nó 6 acessa colunas[1] inexistente", () -> {
            limpar();
            escrever("estoque.csv", "A001\n");
            EstoqueArquivo e = new EstoqueArquivo();
            return verificar(EX_ESTOQUE, chamar(() -> e.consultarQuantidade("A001")));
        });

        add(c, "CT08", CQ, "quantidade não numérica ('A001;abc'): parseInt falha", () -> {
            limpar();
            escrever("estoque.csv", "A001;abc\n");
            EstoqueArquivo e = new EstoqueArquivo();
            return verificar(EX_ESTOQUE, chamar(() -> e.consultarQuantidade("A001")));
        });

        add(c, "CT09", CQ, "entrada inválida: código null", () -> {
            limpar();
            escrever("estoque.csv", "A001;10\n");
            EstoqueArquivo e = new EstoqueArquivo();
            return verificar(EX_ARG, chamar(() -> e.consultarQuantidade(null)));
        });

        add(c, "CT10", CQ, "C5: linha em branco entre produtos é ignorada", () -> {
            limpar();
            escrever("estoque.csv", "A001;10\n\nB002;5\n");
            EstoqueArquivo e = new EstoqueArquivo();
            return verificar("5", chamar(() -> e.consultarQuantidade("B002")));
        });

        add(c, "CT11", CQ, "limite: quantidade negativa no arquivo ('A001;-5')", () -> {
            limpar();
            escrever("estoque.csv", "A001;-5\n");
            EstoqueArquivo e = new EstoqueArquivo();
            return verificar(EX_ESTOQUE, chamar(() -> e.consultarQuantidade("A001")));
        });

        add(c, "CT12", CQ, "recursos: 300 consultas não podem deixar arquivos abertos (Linux)", () -> {
            Path fds = Paths.get("/proc/self/fd");
            String esperado = "crescimento de descritores <= 5";
            if (!Files.isDirectory(fds)) {
                return pulado(esperado, "requer /proc/self/fd (Linux); teste pulado nesta plataforma");
            }
            limpar();
            escrever("estoque.csv", "A001;10\n");
            EstoqueArquivo e = new EstoqueArquivo();
            long antes = contarDescritores(fds);
            for (int i = 0; i < 300; i++) {
                e.consultarQuantidade("A001");
            }
            long crescimento = contarDescritores(fds) - antes;
            return verificar(crescimento <= 5, esperado, "crescimento de descritores = " + crescimento);
        });

        // ---- registrarSaida ------------------------------------------------------

        add(c, "CT13", RS, "S1: saldo suficiente — retorna true E grava a movimentação no arquivo", () -> {
            limpar();
            escrever("estoque.csv", "A001;10\n");
            EstoqueArquivo e = new EstoqueArquivo();
            String r = chamar(() -> e.registrarSaida("A001", 3));
            String esperado = "retorno=true; movimentacoes.txt=\"A001;3\\n\"; ultima=A001";
            String observado = "retorno=" + r + "; movimentacoes.txt=" + q(ler("movimentacoes.txt"))
                    + "; ultima=" + e.getUltimaMovimentacao();
            return verificar(esperado, observado);
        });

        add(c, "CT14", RS, "S1 + C5: após a saída o saldo do produto deve baixar no estoque.csv", () -> {
            limpar();
            escrever("estoque.csv", "A001;10\nB002;25\n");
            EstoqueArquivo e = new EstoqueArquivo();
            String saida = chamar(() -> e.registrarSaida("B002", 3));
            String b = chamar(() -> e.consultarQuantidade("B002"));
            String a = chamar(() -> e.consultarQuantidade("A001"));
            return verificar("saida=true; B002=22; A001=10", "saida=" + saida + "; B002=" + b + "; A001=" + a);
        });

        add(c, "CT15", RS, "S2: saldo insuficiente (11 > 10) — false, sem registro, ultimaMovimentacao intacta", () -> {
            limpar();
            escrever("estoque.csv", "A001;10\n");
            EstoqueArquivo e = new EstoqueArquivo();
            String r = chamar(() -> e.registrarSaida("A001", 11));
            String observado = "retorno=" + r + "; ultima=" + q(e.getUltimaMovimentacao())
                    + "; movimentacoes.txt=" + ler("movimentacoes.txt");
            return verificar("retorno=false; ultima=\"\"; movimentacoes.txt=<inexistente>", observado);
        });

        add(c, "CT16", RS, "S1, limite: quantidade igual ao saldo (10 = 10) é aceita", () -> {
            limpar();
            escrever("estoque.csv", "A001;10\n");
            EstoqueArquivo e = new EstoqueArquivo();
            return verificar("true", chamar(() -> e.registrarSaida("A001", 10)));
        });

        add(c, "CT17", RS, "limite inválido: quantidade = 0", () -> {
            limpar();
            escrever("estoque.csv", "A001;10\n");
            EstoqueArquivo e = new EstoqueArquivo();
            return verificar(EX_ARG, chamar(() -> e.registrarSaida("A001", 0)));
        });

        add(c, "CT18", RS, "entrada inválida: quantidade negativa (-5)", () -> {
            limpar();
            escrever("estoque.csv", "A001;10\n");
            EstoqueArquivo e = new EstoqueArquivo();
            return verificar(EX_ARG, chamar(() -> e.registrarSaida("A001", -5)));
        });

        add(c, "CT19", RS, "entrada inválida: código null", () -> {
            limpar();
            escrever("estoque.csv", "A001;10\n");
            EstoqueArquivo e = new EstoqueArquivo();
            return verificar(EX_ARG, chamar(() -> e.registrarSaida(null, 1)));
        });

        add(c, "CT20", RS, "entrada inválida: código com ';' ('A001;9') — risco de forjar linhas do CSV/log", () -> {
            limpar();
            escrever("estoque.csv", "A001;10\n");
            EstoqueArquivo e = new EstoqueArquivo();
            return verificar(EX_ARG, chamar(() -> e.registrarSaida("A001;9", 1)));
        });

        add(c, "CT21", RS, "S3: IOException ao abrir movimentacoes.txt (é um diretório)", () -> {
            limpar();
            escrever("estoque.csv", "A001;10\n");
            Files.createDirectory(Paths.get("movimentacoes.txt"));
            EstoqueArquivo e = new EstoqueArquivo();
            return verificar(EX_ESTOQUE, chamar(() -> e.registrarSaida("A001", 3)));
        });

        add(c, "CT22", RS, "S4: IOException na escrita (disco cheio simulado com /dev/full, Linux)", () -> {
            Path devFull = Paths.get("/dev/full");
            if (!Files.exists(devFull)) {
                return pulado(EX_ESTOQUE, "requer /dev/full (Linux); teste pulado nesta plataforma");
            }
            limpar();
            String codigo = repetir('A', 9000); // > 8192: força o descarregamento do buffer do FileWriter
            escrever("estoque.csv", codigo + ";10\n");
            Files.createSymbolicLink(Paths.get("movimentacoes.txt"), devFull);
            EstoqueArquivo e = new EstoqueArquivo();
            return verificar(EX_ESTOQUE, chamar(() -> e.registrarSaida(codigo, 3)));
        });

        add(c, "CT23", RS, "interação C2→S2: estoque.csv inexistente não pode virar 'saldo insuficiente'", () -> {
            limpar();
            EstoqueArquivo e = new EstoqueArquivo();
            return verificar(EX_ESTOQUE, chamar(() -> e.registrarSaida("A001", 1)));
        });

        add(c, "CT24", RS, "duas saídas seguidas (3 e 8) com saldo 10: a segunda deve ser recusada", () -> {
            limpar();
            escrever("estoque.csv", "A001;10\n");
            EstoqueArquivo e = new EstoqueArquivo();
            String primeira = chamar(() -> e.registrarSaida("A001", 3));
            String segunda = chamar(() -> e.registrarSaida("A001", 8));
            return verificar("primeira=true; segunda=false", "primeira=" + primeira + "; segunda=" + segunda);
        });

        return c;
    }
}
