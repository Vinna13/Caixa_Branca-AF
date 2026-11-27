/**
 * Erro técnico ou de integridade de dados ao acessar os arquivos do estoque.
 *
 * <p>É uma exceção verificada de propósito: quem chama precisa decidir o que
 * fazer quando o estoque não pôde ser lido ou gravado, em vez de receber um
 * valor "neutro" (0 ou false) que esconde a falha.</p>
 */
public class EstoqueException extends Exception {

    private static final long serialVersionUID = 1L;

    public EstoqueException(String mensagem) {
        super(mensagem);
    }

    public EstoqueException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
