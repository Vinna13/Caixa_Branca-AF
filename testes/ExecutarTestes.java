import java.io.BufferedReader;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Executor dos casos de teste.
 *
 * Uso:  java ExecutarTestes <TITULO> [arquivo-de-saida.tsv]
 *
 * Cada caso é executado em uma JVM separada ("--caso CTxx"): o código original
 * deixa arquivos abertos (vazamento) e isso contaminaria os casos seguintes
 * (no Windows impediria até apagar os arquivos de teste).
 * Este programa sempre termina com código 0: no original, FALHOU significa
 * "defeito do legado confirmado", não erro do teste.
 */
public class ExecutarTestes {

    private static final String MARCA = "@@RESULTADO@@";

    public static void main(String[] args) throws Exception {
        // Saída sempre em UTF-8 (evidências legíveis independentemente da configuração do terminal).
        System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true, "UTF-8"));
        if (args.length == 2 && args[0].equals("--caso")) {
            executarUmCaso(args[1]);
            return;
        }
        String titulo = args.length > 0 ? args[0] : "SUITE";
        String saidaTsv = args.length > 1 ? args[1] : null;

        System.out.println("==== SUITE: " + titulo + " ====");
        System.out.println("Java " + System.getProperty("java.version") + " | "
                + System.getProperty("os.name") + " " + System.getProperty("os.arch")
                + " | diretório de trabalho: " + new File(".").getCanonicalFile().getName());
        System.out.println();

        int passou = 0, falhou = 0, naoExecutado = 0, pulado = 0, erro = 0;
        List<String> linhasTsv = new ArrayList<>();
        linhasTsv.add("id\tmetodo\tdescricao\tsituacao\tesperado\tobservado");

        for (Casos.Caso caso : Casos.todos()) {
            String[] r = rodarEmProcessoSeparado(caso.id);
            String situacao = r[0];
            switch (situacao) {
                case "PASSOU": passou++; break;
                case "FALHOU": falhou++; break;
                case "NAO_EXECUTADO": naoExecutado++; break;
                case "PULADO": pulado++; break;
                default: erro++; break;
            }
            System.out.printf("[%s] %-13s %s | %s%n", caso.id, situacao, caso.metodo, caso.descricao);
            System.out.println("       esperado : " + r[1]);
            System.out.println("       observado: " + r[2]);
            linhasTsv.add(String.join("\t", caso.id, caso.metodo, caso.descricao, situacao, r[1], r[2]));
        }

        System.out.println();
        System.out.println("RESUMO (" + titulo + "): " + passou + " PASSOU | " + falhou + " FALHOU | "
                + naoExecutado + " NAO_EXECUTADO | " + pulado + " PULADO | " + erro + " ERRO_DO_EXECUTOR");

        if (saidaTsv != null) {
            try (PrintWriter pw = new PrintWriter(saidaTsv, "UTF-8")) {
                for (String l : linhasTsv) {
                    pw.println(l);
                }
            }
        }
    }

    private static void executarUmCaso(String id) {
        for (Casos.Caso caso : Casos.todos()) {
            if (caso.id.equals(id)) {
                Casos.Resultado r;
                try {
                    r = caso.corpo.executar();
                } catch (Throwable t) {
                    r = new Casos.Resultado("FALHOU", "(sem exceção inesperada)", "exceção não prevista no teste: " + t);
                }
                System.out.println(MARCA + "\t" + limpar(r.situacao) + "\t" + limpar(r.esperado) + "\t" + limpar(r.observado));
                return;
            }
        }
        System.out.println(MARCA + "\tERRO_DO_EXECUTOR\t-\tcaso inexistente: " + id);
    }

    private static String[] rodarEmProcessoSeparado(String id) throws IOException, InterruptedException {
        String java = System.getProperty("java.home") + File.separator + "bin" + File.separator + "java";
        ProcessBuilder pb = new ProcessBuilder(java, "-cp", System.getProperty("java.class.path"),
                "ExecutarTestes", "--caso", id);
        pb.redirectErrorStream(true);
        Process p = pb.start();
        String resultado = null;
        StringBuilder outras = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
            String linha;
            while ((linha = br.readLine()) != null) {
                if (linha.startsWith(MARCA)) {
                    resultado = linha;
                } else {
                    outras.append(linha).append(' ');
                }
            }
        }
        p.waitFor();
        if (resultado == null) {
            return new String[] {"ERRO_DO_EXECUTOR", "-", "o caso não produziu resultado: " + limpar(outras.toString())};
        }
        String[] partes = resultado.split("\t", -1);
        return new String[] {partes[1], partes[2], partes[3]};
    }

    private static String limpar(String s) {
        return s.replace("\t", " ").replace("\r", " ").replace("\n", "\\n");
    }
}
