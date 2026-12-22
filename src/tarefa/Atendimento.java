package tarefa;

/**
 *
 * @author CG3038751
 */

import service.AtendimentoListener;
import dao.ContaDAO;
import exception.DepositoInvalidoException;
import exception.SaldoInsuficienteException;
import java.sql.SQLException;
import model.ContaCorrente;
import service.BloqueioContas;
import service.ContaService;

public class Atendimento implements Runnable {

    private final int numeroConta;
    private final TipoAtendimento operacao;
    private final double valor;      // usado apenas em depósito e saque
    private final long tempoMs;      // tempo simulado de atendimento

    /**
     * Pausa dentro da operação crítica, entre validar o saldo e gravá-lo.
     * Simula o tempo de autorização/processamento do banco e torna a condição
     * de corrida fácil de observar quando NÃO há sincronização.
     */
    private static final long PROCESSAMENTO_MS = 300;

    private final ContaDAO contaDAO = new ContaDAO();
    private final ContaService contaService = new ContaService();

    private volatile AtendimentoListener listener;

    // true = protege a operação crítica com synchronized; false = sem proteção.
    private volatile boolean sincronizado = true;

    // Como o atendimento terminou (CONCLUIDO ou ERRO). Útil para conferir os resultados.
    private volatile StatusAtendimento statusFinal = StatusAtendimento.AGUARDANDO;

    public Atendimento(int numeroConta, TipoAtendimento operacao, double valor, long tempoMs) {
        this.numeroConta = numeroConta;
        this.operacao = operacao;
        this.valor = valor;
        this.tempoMs = tempoMs;
    }

    /** Construtor para operações que não usam valor (consultas). */
    public Atendimento(int numeroConta, TipoAtendimento operacao, long tempoMs) {
        this(numeroConta, operacao, 0.0, tempoMs);
    }

    public void setListener(AtendimentoListener listener) {
        this.listener = listener;
    }

    public int getNumeroConta() {
        return numeroConta;
    }

    public TipoAtendimento getOperacao() {
        return operacao;
    }

    public double getValor() {
        return valor;
    }

    public StatusAtendimento getStatusFinal() {
        return statusFinal;
    }

    public boolean isSincronizado() {
        return sincronizado;
    }

    /** Liga ou desliga a proteção com synchronized (para comparar os resultados). */
    public void setSincronizado(boolean sincronizado) {
        this.sincronizado = sincronizado;
    }

    private void notificar(StatusAtendimento status, String mensagem) {
        AtendimentoListener l = listener;
        if (l != null) {
            l.aoAtualizar(this, status, mensagem);
        }
    }

    @Override
    public void run() {
        String nomeThread = Thread.currentThread().getName();

        System.out.println(nomeThread + " -> INÍCIO do atendimento | conta "
                + numeroConta + " | operação: " + operacao.getDescricao());
        notificar(StatusAtendimento.EM_ANDAMENTO,
                "Iniciou: " + operacao.getDescricao() + " na conta " + numeroConta);

        StatusAtendimento situacao = StatusAtendimento.CONCLUIDO;
        String resultado;

        try {
            // Simula o tempo do atendimento (fora da região crítica: não precisa de proteção).
            Thread.sleep(tempoMs);

            String mensagem;
            if (sincronizado) {
                // Bloco sincronizado: só a operação crítica fica protegida.
                // Atendimentos de contas diferentes usam monitores diferentes.
                synchronized (BloqueioContas.de(numeroConta)) {
                    mensagem = processarOperacao();
                }
            } else {
                mensagem = processarOperacao();
            }

            if (mensagem == null) {
                situacao = StatusAtendimento.ERRO;
                resultado = "Conta " + numeroConta + " não encontrada.";
            } else {
                resultado = mensagem;
            }

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            situacao = StatusAtendimento.ERRO;
            resultado = "Atendimento interrompido.";
        } catch (SQLException e) {
            situacao = StatusAtendimento.ERRO;
            resultado = "Erro de banco de dados: " + e.getMessage();
        } catch (SaldoInsuficienteException | DepositoInvalidoException e) {
            situacao = StatusAtendimento.ERRO;
            resultado = "Operação recusada: " + e.getMessage();
        } catch (RuntimeException e) {
            situacao = StatusAtendimento.ERRO;
            resultado = "Falha inesperada: " + e;
        }

        statusFinal = situacao;

        System.out.println(nomeThread + " -> " + resultado);
        System.out.println(nomeThread + " -> TÉRMINO do atendimento | conta "
                + numeroConta + " | operação: " + operacao.getDescricao());

        notificar(situacao, resultado);
    }

    /**
     * OPERAÇÃO CRÍTICA: lê a conta no banco, valida/altera o saldo e grava.
     * Devolve a mensagem de resultado, ou null se a conta não existir.
     *
     * A leitura precisa estar AQUI dentro (e não antes do synchronized);
     * senão a thread poderia validar com um saldo já desatualizado.
     */
    private String processarOperacao()
            throws SQLException, InterruptedException, SaldoInsuficienteException, DepositoInvalidoException {

        ContaCorrente conta = contaDAO.buscarPorNumero(numeroConta);   // 1) lê o saldo
        if (conta == null) {
            return null;
        }

        switch (operacao) {
            case DEPOSITO:
                contaService.depositarValor(conta, valor);             // 2) valida e altera em memória
                Thread.sleep(PROCESSAMENTO_MS);
                contaDAO.atualizarSaldo(conta);                        // 3) grava
                return String.format("Depósito de R$ %.2f realizado na conta %d. Novo saldo: R$ %.2f",
                        valor, conta.getNumero(), conta.getSaldo());

            case SAQUE:
                contaService.sacarValor(conta, valor);                 // 2) valida e altera em memória
                Thread.sleep(PROCESSAMENTO_MS);
                contaDAO.atualizarSaldo(conta);                        // 3) grava
                return String.format("Saque de R$ %.2f realizado na conta %d. Novo saldo: R$ %.2f",
                        valor, conta.getNumero(), conta.getSaldo());

            case CONSULTA_DADOS:
                return String.format("Conta nº %d | Titular: %s | Saldo: R$ %.2f",
                        conta.getNumero(), conta.getTitular(), conta.getSaldo());

            case CONSULTA_SALDO:
            default:
                return String.format("Saldo da conta %d: R$ %.2f",
                        conta.getNumero(), conta.getSaldo());
        }
    }
}
