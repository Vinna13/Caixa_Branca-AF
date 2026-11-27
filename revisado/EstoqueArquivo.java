import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Controle de estoque baseado em arquivos (versão revisada).
 *
 * <p>Formato de {@code estoque.csv}: uma linha por produto, {@code codigo;quantidade}
 * (UTF-8). Linhas em branco são ignoradas. Cada saída é registrada em
 * {@code movimentacoes.txt} (acrescentando ao final) e o saldo é baixado em
 * {@code estoque.csv}.</p>
 *
 * <p>Contrato de erros:
 * <ul>
 *   <li>argumento inválido (código nulo/vazio/com {@code ;} ou quebra de linha,
 *       quantidade &lt;= 0) &rarr; {@link IllegalArgumentException};</li>
 *   <li>falha de E/S ou arquivo com conteúdo inválido &rarr; {@link EstoqueException}
 *       (nunca é silenciada);</li>
 *   <li>saldo insuficiente &rarr; {@code registrarSaida} devolve {@code false}
 *       (regra de negócio, não é erro técnico).</li>
 * </ul></p>
 */
public class EstoqueArquivo {

    private static final String SEPARADOR = ";";
    private static final Charset CODIFICACAO = StandardCharsets.UTF_8;
    /** Caracteres que quebrariam o formato CSV/log se aceitos num código. */
    private static final Pattern CARACTERES_RESERVADOS = Pattern.compile("[;\\r\\n]");

    private final Path arquivoEstoque;
    private final Path arquivoMovimentacoes;
    /** Código do produto da última saída registrada com sucesso ("" se nenhuma). */
    private String ultimaMovimentacao = "";

    /** Usa {@code estoque.csv} e {@code movimentacoes.txt} no diretório atual. */
    public EstoqueArquivo() {
        this(Paths.get("estoque.csv"), Paths.get("movimentacoes.txt"));
    }

    /** Permite informar os caminhos (facilita testes e uso em outros diretórios). */
    public EstoqueArquivo(Path arquivoEstoque, Path arquivoMovimentacoes) {
        this.arquivoEstoque = Objects.requireNonNull(arquivoEstoque, "arquivoEstoque");
        this.arquivoMovimentacoes = Objects.requireNonNull(arquivoMovimentacoes, "arquivoMovimentacoes");
    }

    /**
     * Consulta o saldo de um produto.
     *
     * @param codigo código do produto (obrigatório)
     * @return saldo do produto; {@code 0} se o código não estiver cadastrado
     * @throws IllegalArgumentException se o código for inválido
     * @throws EstoqueException se o arquivo não puder ser lido ou tiver linha inválida
     */
    public synchronized int consultarQuantidade(String codigo) throws EstoqueException {
        String codigoNormalizado = normalizarCodigo(codigo);
        try (BufferedReader leitor = abrirLeitor()) { // fechado automaticamente
            String linha;
            int numeroLinha = 0;
            while ((linha = leitor.readLine()) != null) {
                numeroLinha++;
                if (linha.trim().isEmpty()) {
                    continue;
                }
                String[] colunas = separarLinha(linha, numeroLinha);
                if (colunas[0].trim().equals(codigoNormalizado)) {
                    return interpretarQuantidade(colunas[1], numeroLinha);
                }
            }
            return 0; // produto não cadastrado
        } catch (IOException e) {
            throw new EstoqueException("Falha ao ler o arquivo de estoque: " + arquivoEstoque, e);
        }
    }

    /**
     * Registra a saída de uma quantidade, se houver saldo suficiente.
     *
     * <p>Ordem: (1) acrescenta a movimentação ao log; (2) baixa o saldo no CSV.
     * Se o passo 1 falhar nada foi alterado. Não há transação entre os dois
     * arquivos: se o passo 2 falhar o log já contém a movimentação (ver README,
     * seção Limitações).</p>
     *
     * @param codigo código do produto (obrigatório)
     * @param quantidade quantidade a retirar (deve ser &gt; 0)
     * @return {@code true} se a saída foi registrada; {@code false} se o saldo é insuficiente
     * @throws IllegalArgumentException se o código ou a quantidade forem inválidos
     * @throws EstoqueException se houver falha de leitura/gravação
     */
    public synchronized boolean registrarSaida(String codigo, int quantidade) throws EstoqueException {
        String codigoNormalizado = normalizarCodigo(codigo);
        if (quantidade <= 0) {
            throw new IllegalArgumentException("A quantidade da saída deve ser maior que zero: " + quantidade);
        }
        int disponivel = consultarQuantidade(codigoNormalizado);
        if (quantidade > disponivel) {
            return false; // saldo insuficiente
        }
        gravarMovimentacao(codigoNormalizado, quantidade);
        atualizarSaldo(codigoNormalizado, disponivel - quantidade);
        ultimaMovimentacao = codigoNormalizado;
        return true;
    }

    /** @return código do produto da última saída registrada com sucesso ("" se nenhuma) */
    public synchronized String getUltimaMovimentacao() {
        return ultimaMovimentacao;
    }

    // ---------------------------------------------------------------- auxiliares

    /**
     * Abre o leitor do estoque. É {@code protected} para que os testes possam
     * substituir por um leitor que falha (test double) e exercitar o caminho de
     * erro de leitura, difícil de provocar com um arquivo real.
     */
    protected BufferedReader abrirLeitor() throws IOException {
        return Files.newBufferedReader(arquivoEstoque, CODIFICACAO);
    }

    /** Valida o código e devolve-o sem espaços nas pontas. */
    private static String normalizarCodigo(String codigo) {
        if (codigo == null || codigo.trim().isEmpty()) {
            throw new IllegalArgumentException("O código do produto não pode ser nulo ou vazio.");
        }
        if (CARACTERES_RESERVADOS.matcher(codigo).find()) {
            throw new IllegalArgumentException("O código do produto não pode conter ';' nem quebra de linha.");
        }
        return codigo.trim();
    }

    /** Divide a linha em colunas e garante que há ao menos {@code codigo;quantidade}. */
    private static String[] separarLinha(String linha, int numeroLinha) throws EstoqueException {
        String[] colunas = linha.split(SEPARADOR, -1);
        if (colunas.length < 2) {
            throw new EstoqueException("Linha " + numeroLinha
                    + " do estoque é inválida (esperado 'codigo;quantidade'): " + linha);
        }
        return colunas;
    }

    /** Converte o texto da quantidade; rejeita texto não numérico e valores negativos. */
    private static int interpretarQuantidade(String texto, int numeroLinha) throws EstoqueException {
        try {
            int valor = Integer.parseInt(texto.trim());
            if (valor < 0) {
                throw new EstoqueException("Linha " + numeroLinha + ": quantidade negativa no estoque (" + valor + ")");
            }
            return valor;
        } catch (NumberFormatException e) {
            throw new EstoqueException("Linha " + numeroLinha + ": quantidade não numérica ('" + texto + "')", e);
        }
    }

    /** Acrescenta uma linha ao log de movimentações; o arquivo é fechado pela própria chamada. */
    private void gravarMovimentacao(String codigo, int quantidade) throws EstoqueException {
        String registro = codigo + SEPARADOR + quantidade + System.lineSeparator();
        try {
            Files.write(arquivoMovimentacoes, registro.getBytes(CODIFICACAO),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new EstoqueException("Falha ao gravar a movimentação em " + arquivoMovimentacoes, e);
        }
    }

    /** Grava o novo saldo do produto em {@code estoque.csv}, preservando as demais linhas. */
    private void atualizarSaldo(String codigo, int novoSaldo) throws EstoqueException {
        try {
            List<String> linhas = Files.readAllLines(arquivoEstoque, CODIFICACAO);
            substituirSaldo(linhas, codigo, novoSaldo);
            gravarSubstituindo(linhas);
        } catch (IOException e) {
            throw new EstoqueException("Falha ao atualizar o saldo em " + arquivoEstoque, e);
        }
    }

    /** Troca, na lista, o saldo da primeira linha do produto (mesma regra de busca da consulta). */
    private static void substituirSaldo(List<String> linhas, String codigo, int novoSaldo)
            throws EstoqueException {
        for (int i = 0; i < linhas.size(); i++) {
            String linha = linhas.get(i);
            if (linha.trim().isEmpty()) {
                continue;
            }
            String[] colunas = separarLinha(linha, i + 1);
            if (colunas[0].trim().equals(codigo)) {
                colunas[1] = String.valueOf(novoSaldo);
                linhas.set(i, String.join(SEPARADOR, colunas));
                return;
            }
        }
        throw new EstoqueException("Produto não encontrado ao atualizar o saldo: " + codigo);
    }

    /**
     * Escreve num arquivo temporário e o move sobre o original: se algo falhar
     * no meio, {@code estoque.csv} não fica pela metade.
     */
    private void gravarSubstituindo(List<String> linhas) throws IOException {
        Path temporario = Files.createTempFile(arquivoEstoque.toAbsolutePath().getParent(), "estoque", ".tmp");
        try {
            Files.write(temporario, linhas, CODIFICACAO);
            Files.move(temporario, arquivoEstoque,
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException | RuntimeException e) {
            removerTemporario(temporario, e);
            throw e;
        }
    }

    /** Tenta apagar o temporário; se não conseguir, anexa a falha à exceção original (nada é engolido). */
    private static void removerTemporario(Path temporario, Throwable causa) {
        try {
            Files.deleteIfExists(temporario);
        } catch (IOException falhaNaLimpeza) {
            causa.addSuppressed(falhaNaLimpeza);
        }
    }
}
