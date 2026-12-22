package dao;

import java.sql.*;

import exception.ContaNaoEncontradaException;
import exception.DepositoInvalidoException;
import exception.SaldoInsuficienteException;
import model.ContaCorrente;
import model.RegistroTransferencia;

import java.util.ArrayList;
import java.util.List;
import strategy.TarifaStrategy;

/**
 *
 * @author CG3038751
 */
public class ContaDAO {
    public void inserir(ContaCorrente conta) throws SQLException{
        String sql = "INSERT INTO contas (numero, titular, saldo) VALUES (?, ?, ?)";
        
        try (Connection conn = Conexao.getConnection(); 
             PreparedStatement stmt = conn.prepareStatement(sql);) 
        {   
            stmt.setInt(1, conta.getNumero());
            stmt.setString(2, conta.getTitular());
            stmt.setDouble(3, conta.getSaldo());
            stmt.executeUpdate();
        }
        
    }
    
    public List<ContaCorrente> listar() throws SQLException {
        List<ContaCorrente> listaContas = new ArrayList<>();
        String sql = "SELECT * FROM contas";
        
        try (Connection conn = Conexao.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) 
        {    
            while (rs.next()) {
                int numero = rs.getInt("numero");
                String titular = rs.getString("titular");
                double saldo = rs.getDouble("saldo");
                
                ContaCorrente conta = new ContaCorrente(numero, titular, saldo);
                listaContas.add(conta);
            }
        }
        
        return listaContas;
    }
    
    public ContaCorrente buscarPorNumero(int numero) throws SQLException {
        ContaCorrente c = null;
        String sql = "SELECT * FROM contas WHERE numero = ?";
        
        try (Connection conn = Conexao.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) 
        {
            stmt.setInt(1, numero);
            try (ResultSet rs = stmt.executeQuery()) {
               
                if (rs.next()) {
                    int num = rs.getInt("numero");
                    String titular = rs.getString("titular");
                    double saldo = rs.getDouble("saldo");
                    
                    c = new ContaCorrente(num, titular, saldo);
                }
            }
        }
        
        return c; 
    }
    
    public void atualizarSaldo(ContaCorrente conta) throws SQLException{
        String sql = "UPDATE contas SET saldo=? WHERE numero=?";
    
        try (Connection conn = Conexao.getConnection(); 
             PreparedStatement stmt = conn.prepareStatement(sql);) 
        {
            stmt.setDouble(1, conta.getSaldo());
            stmt.setInt(2, conta.getNumero());
            stmt.executeUpdate();
        }
    }
    
    /**
     * Deposita direto no banco e devolve o novo saldo.
     * Usa a mesma operação atômica do saque, para que servidor e Tela Inicial
     * nunca sobrescrevam o saldo um do outro.
     */
    public double depositar(int numero, double valor)
            throws SQLException, ContaNaoEncontradaException, DepositoInvalidoException {
        try {
            return aplicarOperacao(numero, valor, true);
        } catch (SaldoInsuficienteException e) {
            throw new IllegalStateException(e); // depósito nunca lança saldo insuficiente
        }
    }

    /** Saca direto no banco e devolve o novo saldo. */
    public double sacar(int numero, double valor)
            throws SQLException, ContaNaoEncontradaException, SaldoInsuficienteException {
        try {
            return aplicarOperacao(numero, valor, false);
        } catch (DepositoInvalidoException e) {
            throw new IllegalStateException(e); // saque nunca lança depósito inválido
        }
    }

    /**
     * Lê o saldo atual com a linha TRAVADA (FOR UPDATE), aplica a regra de negócio
     * da ContaCorrente e grava o resultado, tudo na mesma transação. Assim o saldo
     * usado é sempre o que está no banco no momento da operação, mesmo que outro
     * programa (servidor, Tela Inicial, atendimentos) tenha alterado a conta antes.
     */
    private double aplicarOperacao(int numero, double valor, boolean deposito)
            throws SQLException, ContaNaoEncontradaException,
                   SaldoInsuficienteException, DepositoInvalidoException {

        String selectSql = "SELECT titular, saldo FROM contas WHERE numero = ? FOR UPDATE";
        String updateSql = "UPDATE contas SET saldo = ? WHERE numero = ?";

        try (Connection conn = Conexao.getConnection()) {
            conn.setAutoCommit(false);
            try {
                ContaCorrente conta;
                try (PreparedStatement sel = conn.prepareStatement(selectSql)) {
                    sel.setInt(1, numero);
                    try (ResultSet rs = sel.executeQuery()) {
                        if (!rs.next()) {
                            throw new ContaNaoEncontradaException("Conta " + numero + " não encontrada.");
                        }
                        conta = new ContaCorrente(numero, rs.getString("titular"), rs.getDouble("saldo"));
                    }
                }

                if (deposito) {
                    conta.depositar(valor);
                } else {
                    conta.sacar(valor);
                }

                try (PreparedStatement upd = conn.prepareStatement(updateSql)) {
                    upd.setDouble(1, conta.getSaldo());
                    upd.setInt(2, numero);
                    upd.executeUpdate();
                }

                conn.commit();
                return conta.getSaldo();

            } catch (SQLException | ContaNaoEncontradaException
                     | SaldoInsuficienteException | DepositoInvalidoException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public void deletar(int numero) throws SQLException{
        String sql = "DELETE FROM contas WHERE numero=?";
        
        try (Connection conn = Conexao.getConnection(); 
             PreparedStatement stmt = conn.prepareStatement(sql);)
        {
            stmt.setInt(1, numero);
            stmt.executeUpdate();
        }
    }
    
    /**
     * Transfere valor entre duas contas, tudo em UMA transação:
     *  1) trava as duas contas (FOR UPDATE, sempre em ordem crescente de número,
     *     para dois processos nunca ficarem esperando um ao outro);
     *  2) calcula a tarifa e confere o saldo com o valor que está NO BANCO agora;
     *  3) debita a origem (valor + tarifa), credita o destino e registra o histórico.
     * Qualquer falha desfaz tudo (rollback) e é LANÇADA para quem chamou.
     *
     * @return o valor da tarifa cobrada
     */
    public double transferir(int numeroOrigem, int numeroDestino, double valor, TarifaStrategy tipoTarifa)
            throws SQLException, ContaNaoEncontradaException,
                   SaldoInsuficienteException, DepositoInvalidoException {

        if (numeroOrigem == numeroDestino) {
            throw new IllegalArgumentException("As contas de origem e destino devem ser diferentes.");
        }
        if (!Double.isFinite(valor) || valor <= 0) {
            throw new DepositoInvalidoException("O valor da transferência deve ser maior do que zero.");
        }

        String travarSql = "SELECT numero, titular, saldo FROM contas WHERE numero IN (?, ?) ORDER BY numero FOR UPDATE";
        String origemSql = "UPDATE contas SET saldo = saldo - ? WHERE numero = ?";
        String destinoSql = "UPDATE contas SET saldo = saldo + ? WHERE numero = ?";
        String registroSql = "INSERT INTO transferencias (nOrigem, nDestino, valor, valorTarifa, tipoTarifa, dataTransferencia) VALUES (?, ?, ?, ?, ?, now())";

        try (Connection conn = Conexao.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // 1) Trava as duas contas e lê os saldos atuais
                ContaCorrente origem = null;
                boolean destinoExiste = false;
                try (PreparedStatement travar = conn.prepareStatement(travarSql)) {
                    travar.setInt(1, numeroOrigem);
                    travar.setInt(2, numeroDestino);
                    try (ResultSet rs = travar.executeQuery()) {
                        while (rs.next()) {
                            int numero = rs.getInt("numero");
                            if (numero == numeroOrigem) {
                                origem = new ContaCorrente(numero, rs.getString("titular"), rs.getDouble("saldo"));
                            } else if (numero == numeroDestino) {
                                destinoExiste = true;
                            }
                        }
                    }
                }
                if (origem == null) {
                    throw new ContaNaoEncontradaException("Conta de origem " + numeroOrigem + " não encontrada.");
                }
                if (!destinoExiste) {
                    throw new ContaNaoEncontradaException("Conta de destino " + numeroDestino + " não encontrada.");
                }

                // 2) Tarifa e conferência de saldo (valor + tarifa) sobre o saldo travado
                double valorTarifa = tipoTarifa.calcular(origem.getSaldo(), valor);
                origem.sacar(valor + valorTarifa); // lança SaldoInsuficienteException se não couber

                // 3) Débito, crédito e histórico
                try (PreparedStatement debito = conn.prepareStatement(origemSql);
                     PreparedStatement credito = conn.prepareStatement(destinoSql);
                     PreparedStatement registro = conn.prepareStatement(registroSql)) {

                    debito.setDouble(1, valor + valorTarifa);
                    debito.setInt(2, numeroOrigem);
                    debito.executeUpdate();

                    credito.setDouble(1, valor);
                    credito.setInt(2, numeroDestino);
                    credito.executeUpdate();

                    registro.setInt(1, numeroOrigem);
                    registro.setInt(2, numeroDestino);
                    registro.setDouble(3, valor);
                    registro.setDouble(4, valorTarifa);
                    registro.setString(5, tipoTarifa.name());
                    registro.executeUpdate();
                }

                conn.commit();
                return valorTarifa;

            } catch (SQLException | ContaNaoEncontradaException
                     | SaldoInsuficienteException | RuntimeException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }
    
    
    public List<RegistroTransferencia> listarTransferencias() throws SQLException {
        List<RegistroTransferencia> listaTransferencias = new ArrayList<>();
        String sql = "SELECT * FROM transferencias";
        
        try (Connection conn = Conexao.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) 
        {    
            while (rs.next()) {
                /*int numero = rs.getInt("numero");
                String titular = rs.getString("titular");
                double saldo = rs.getDouble("saldo");
                String tarifa = rs.getString("tarifa");
                TarifaStrategy tarifaEnum = TarifaStrategy.valueOf(tarifa);*/
                
                int id = rs.getInt("id");
                int nOrigem = rs.getInt("nOrigem");
                int nDestino = rs.getInt("nDestino");
                double valor = rs.getDouble("valor");
                double valorTarifa = rs.getDouble("valorTarifa");
                String tipoTarifa = rs.getString("tipoTarifa");
                Timestamp data = rs.getTimestamp("dataTransferencia");
                String dataTransferencia = String.valueOf(data);
                
                
                RegistroTransferencia registro = new RegistroTransferencia(id, nOrigem, nDestino, valor, valorTarifa, tipoTarifa, dataTransferencia);
                listaTransferencias.add(registro);
            }
        }
        
        return listaTransferencias;
    }
    
}
