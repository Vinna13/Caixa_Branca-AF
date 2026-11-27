import java.io.BufferedReader;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Comprova quais caminhos do grafo cada cenário percorre, usando a cópia
 * instrumentada do original. Cada cenário roda em uma JVM nova, num diretório
 * temporário vazio (o original deixa arquivos abertos).
 *
 * Uso: java TraceCaminhos        (executor)
 */
public class TraceCaminhos {

    // id | descrição | caminho esperado no método chamado (CQ ou RS)
    private static final String[][] CENARIOS = {
        {"C1", "consultarQuantidade: estoque.csv vazio", "CQ", "1-2-3-8"},
        {"C2", "consultarQuantidade: estoque.csv inexistente", "CQ", "1-2-7-8"},
        {"C3", "consultarQuantidade: IOException em readLine (leitor falso)", "CQ", "1-2-3-7-8"},
        {"C4", "consultarQuantidade: código na 1ª linha", "CQ", "1-2-3-4-5-6-8"},
        {"C5", "consultarQuantidade: código na 2ª linha", "CQ", "1-2-3-4-5-3-4-5-6-8"},
        {"C1+C5", "consultarQuantidade: código inexistente (laço até EOF)", "CQ", "1-2-3-4-5-3-4-5-3-8"},
        {"C4x", "consultarQuantidade: linha sem ';' (exceção no nó 6)", "CQ", "1-2-3-4-5-6"},
        {"S1", "registrarSaida: saldo suficiente, escrita ok", "RS", "1-2-3-4-5-8"},
        {"S2", "registrarSaida: saldo insuficiente", "RS", "1-2-7-8"},
        {"S3", "registrarSaida: IOException ao abrir movimentacoes.txt", "RS", "1-2-3-6-7-8"},
        {"S4", "registrarSaida: IOException na escrita (/dev/full, Linux)", "RS", "1-2-3-4-6-7-8"},
    };

    public static void main(String[] args) throws Exception {
        System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true, "UTF-8"));
        if (args.length == 1) {
            filho(args[0]);
            return;
        }
        System.out.println("Trace dos caminhos (cópia instrumentada do original)");
        System.out.println("id    | caminho esperado          | caminho observado         | situação | cenário");
        for (String[] c : CENARIOS) {
            String obs = executarFilho(c[0]);
            String observado = obs.startsWith("PULADO") ? obs : obs.split(" ")[0];
            String situacao = observado.equals(c[3]) ? "CONFERE" : (obs.startsWith("PULADO") ? "PULADO" : "DIVERGE");
            System.out.printf("%-5s | %-25s | %-25s | %-8s | %s%n", c[0], c[3], observado, situacao, c[1]);
        }
    }

    private static String executarFilho(String id) throws Exception {
        Path dir = Files.createTempDirectory("trace-caminho");
        String java = System.getProperty("java.home") + File.separator + "bin" + File.separator + "java";
        ProcessBuilder pb = new ProcessBuilder(java, "-cp", Paths.get(System.getProperty("java.class.path")).toAbsolutePath().toString(),
                "TraceCaminhos", id);
        pb.directory(dir.toFile());
        pb.redirectErrorStream(true);
        Process p = pb.start();
        String resultado = "ERRO";
        try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
            String l;
            while ((l = br.readLine()) != null) {
                if (l.startsWith("@")) {
                    resultado = l.substring(1);
                }
            }
        }
        p.waitFor();
        return resultado;
    }

    private static void escrever(String nome, String conteudo) throws IOException {
        Files.write(Paths.get(nome), conteudo.getBytes(StandardCharsets.UTF_8));
    }

    private static void filho(String id) throws Exception {
        String metodo = "CQ";
        for (String[] c : CENARIOS) {
            if (c[0].equals(id)) {
                metodo = c[2];
            }
        }
        EstoqueArquivo e = new EstoqueArquivo();
        try {
            switch (id) {
                case "C1":
                    escrever("estoque.csv", "");
                    e.consultarQuantidade("A001");
                    break;
                case "C2":
                    e.consultarQuantidade("A001");
                    break;
                case "C3":
                    escrever("estoque.csv", "A001;10\n");
                    new EstoqueArquivo() {
                        @Override
                        protected BufferedReader abrir() {
                            return new BufferedReader(new Reader() {
                                @Override
                                public int read(char[] b, int o, int l) throws IOException {
                                    throw new IOException("falha simulada");
                                }

                                @Override
                                public void close() {
                                }
                            });
                        }
                    }.consultarQuantidade("A001");
                    break;
                case "C4":
                    escrever("estoque.csv", "A001;10\n");
                    e.consultarQuantidade("A001");
                    break;
                case "C5":
                    escrever("estoque.csv", "A001;10\nB002;25\n");
                    e.consultarQuantidade("B002");
                    break;
                case "C1+C5":
                    escrever("estoque.csv", "A001;10\nB002;25\n");
                    e.consultarQuantidade("Z999");
                    break;
                case "C4x":
                    escrever("estoque.csv", "A001\n");
                    e.consultarQuantidade("A001");
                    break;
                case "S1":
                    escrever("estoque.csv", "A001;10\n");
                    e.registrarSaida("A001", 3);
                    break;
                case "S2":
                    escrever("estoque.csv", "A001;10\n");
                    e.registrarSaida("A001", 11);
                    break;
                case "S3":
                    escrever("estoque.csv", "A001;10\n");
                    Files.createDirectory(Paths.get("movimentacoes.txt"));
                    e.registrarSaida("A001", 3);
                    break;
                case "S4":
                    if (!Files.exists(Paths.get("/dev/full"))) {
                        System.out.println("@PULADO (requer /dev/full, Linux)");
                        return;
                    }
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < 9000; i++) {
                        sb.append('A');
                    }
                    escrever("estoque.csv", sb + ";10\n");
                    Files.createSymbolicLink(Paths.get("movimentacoes.txt"), Paths.get("/dev/full"));
                    e.registrarSaida(sb.toString(), 3);
                    break;
                default:
                    throw new IllegalArgumentException(id);
            }
        } catch (RuntimeException ex) {
            // esperado só em C4x: ArrayIndexOutOfBoundsException sai do método
            System.out.println("@" + ("CQ".equals(metodo) ? T.caminhoCq() : T.caminhoRs())
                    + " (exceção " + ex.getClass().getSimpleName() + " propagada)");
            return;
        }
        System.out.println("@" + ("CQ".equals(metodo) ? T.caminhoCq() : T.caminhoRs()));
    }
}
