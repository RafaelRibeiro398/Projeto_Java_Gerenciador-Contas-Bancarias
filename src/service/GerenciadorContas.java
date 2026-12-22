package service;

import dao.ContaDAO;
import exception.ContaNaoEncontradaException;
import exception.DepositoInvalidoException;
import exception.SaldoInsuficienteException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import model.ContaCorrente;

/**
 * Localiza contas e executa as operações bancárias (Aula 10).
 *
 * As contas NÃO ficam mais em memória: a ÚNICA fonte de dados é o banco
 * (tabela "contas"), a mesma usada pela Tela Inicial. Assim, servidor e
 * Tela Inicial sempre enxergam as mesmas contas e os mesmos saldos.
 *
 * As regras de negócio (saldo suficiente, valor positivo) continuam na classe
 * do modelo (ContaCorrente), aplicadas pelo ContaDAO dentro de uma transação
 * que trava a linha da conta (SELECT ... FOR UPDATE). Isso mantém a proteção
 * contra acesso concorrente (Aula 09) mesmo com vários clientes conectados e
 * mesmo que outra tela altere a mesma conta ao mesmo tempo.
 */
public class GerenciadorContas {

    private final ContaDAO contaDAO = new ContaDAO();

    /**
     * Fotografia das contas para exibição na tela do servidor, ordenada pelo número.
     * Cada linha é {Integer numero, String titular, Double saldo}.
     */
    public List<Object[]> resumoContas() throws SQLException {
        List<ContaCorrente> ordenadas = new ArrayList<>(contaDAO.listar());
        ordenadas.sort(Comparator.comparingInt(ContaCorrente::getNumero));

        List<Object[]> resumo = new ArrayList<>();
        for (ContaCorrente conta : ordenadas) {
            resumo.add(new Object[]{conta.getNumero(), conta.getTitular(), conta.getSaldo()});
        }
        return resumo;
    }

    public double consultarSaldo(int numero) throws ContaNaoEncontradaException, SQLException {
        ContaCorrente conta = contaDAO.buscarPorNumero(numero);
        if (conta == null) {
            throw new ContaNaoEncontradaException("Conta " + numero + " não encontrada.");
        }
        return conta.getSaldo();
    }

    /** Deposita e devolve o novo saldo. */
    public double depositar(int numero, double valor)
            throws ContaNaoEncontradaException, DepositoInvalidoException, SQLException {
        return contaDAO.depositar(numero, valor);
    }

    /** Saca e devolve o novo saldo. A verificação do saldo e a gravação ficam na mesma transação. */
    public double sacar(int numero, double valor)
            throws ContaNaoEncontradaException, SaldoInsuficienteException, SQLException {
        return contaDAO.sacar(numero, valor);
    }
}
