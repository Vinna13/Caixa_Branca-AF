/** Registra os nós percorridos (usado só pela cópia instrumentada do original). */
public final class T {
    private static final StringBuilder CQ = new StringBuilder();
    private static final StringBuilder RS = new StringBuilder();

    private T() {
    }

    public static boolean cq(int no) {
        if (CQ.length() > 0) {
            CQ.append('-');
        }
        CQ.append(no);
        return true;
    }

    public static boolean rs(int no) {
        if (RS.length() > 0) {
            RS.append('-');
        }
        RS.append(no);
        return true;
    }

    public static String caminhoCq() {
        return CQ.toString();
    }

    public static String caminhoRs() {
        return RS.toString();
    }
}
