package tarefa;

/**
 *
 * @author CG3038751
 */

/**
 * Operações bancárias que um atendimento pode realizar.
 */
public enum TipoAtendimento {
    CONSULTA_SALDO("Consulta de saldo"),
    DEPOSITO("Depósito"),
    SAQUE("Saque"),
    CONSULTA_DADOS("Consulta dos dados da conta");

    private final String descricao;

    TipoAtendimento(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }

    /** Usado pelos componentes visuais (JComboBox) para exibir o nome. */
    @Override
    public String toString() {
        return descricao;
    }
}
