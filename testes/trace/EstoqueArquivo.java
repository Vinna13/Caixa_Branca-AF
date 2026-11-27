import java.io.BufferedReader;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

/**
 * CÓPIA INSTRUMENTADA do original/EstoqueArquivo.java — NÃO é o código entregue.
 * Única mudança de lógica: o leitor passa por abrir() (para simular o caminho C3);
 * as chamadas T.cq(n)/T.rs(n) apenas registram o nó do grafo que está sendo executado.
 */
public class EstoqueArquivo {
    private String ultimaMovimentacao = "";

    protected BufferedReader abrir() throws IOException {
        return new BufferedReader(new FileReader("estoque.csv"));
    }

    public int consultarQuantidade(String codigo) {
        T.cq(1);
        int quantidade = 0;
        try {
            T.cq(2);
            BufferedReader leitor = abrir();
            String linha;
            while (T.cq(3) && ((linha = leitor.readLine()) != null)) {
                T.cq(4);
                String[] colunas = linha.split(";");
                T.cq(5);
                if (colunas[0].equals(codigo)) {
                    T.cq(6);
                    quantidade = Integer.parseInt(colunas[1]);
                    break;
                }
            }
        } catch (IOException e) {
            T.cq(7);
            // Erro de leitura ignorado.
        }
        T.cq(8);
        return quantidade;
    }

    public boolean registrarSaida(String codigo, int quantidade) {
        T.rs(1);
        int disponivel = consultarQuantidade(codigo);
        T.rs(2);
        if (quantidade <= disponivel) {
            try {
                T.rs(3);
                FileWriter escrita = new FileWriter("movimentacoes.txt", true);
                T.rs(4);
                escrita.write(codigo + ";" + quantidade + "\n");
                T.rs(5);
                ultimaMovimentacao = codigo;
                T.rs(8);
                return true;
            } catch (IOException e) {
                T.rs(6);
                // Falha ignorada.
            }
        }
        T.rs(7);
        T.rs(8);
        return false;
    }

    public String getUltimaMovimentacao() {
        return ultimaMovimentacao;
    }
}
