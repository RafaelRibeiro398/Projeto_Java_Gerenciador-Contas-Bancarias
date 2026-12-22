package exception;

/**
 * Lançada quando o número de conta informado não existe no servidor.
 */
public class ContaNaoEncontradaException extends Exception {
    public ContaNaoEncontradaException(String mensagem) {
        super(mensagem);
    }
}
