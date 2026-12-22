package rede;

/**
 *
 * @author cg3038751
 */

public interface OuvinteServidor {

    /** Uma mensagem para o registro de eventos (conexão, solicitação, resposta, erro). */
    void aoRegistrar(String mensagem);

    /** Algo mudou: servidor iniciou/parou, cliente entrou/saiu ou um saldo foi alterado. */
    void aoMudarEstado();
}
