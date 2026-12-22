package tarefa;

/**
 *
 * @author CG3038751
 */

/**
 * Situações possíveis de um atendimento durante sua execução.
 */
public enum StatusAtendimento {
    AGUARDANDO("Aguardando"),
    EM_ANDAMENTO("Em andamento"),
    CONCLUIDO("Concluído"),
    ERRO("Erro");

    private final String rotulo;

    StatusAtendimento(String rotulo) {
        this.rotulo = rotulo;
    }

    public String getRotulo() {
        return rotulo;
    }
}
