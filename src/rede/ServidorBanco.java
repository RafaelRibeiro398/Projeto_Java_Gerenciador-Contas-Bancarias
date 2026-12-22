package rede;

import exception.ContaNaoEncontradaException;
import exception.DepositoInvalidoException;
import exception.SaldoInsuficienteException;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.sql.SQLException;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import service.GerenciadorContas;

/**
 *
 * @author cg3038751
 */
public class ServidorBanco {

    private final GerenciadorContas gerenciador = new GerenciadorContas();
    private final OuvinteServidor ouvinte;

    private final Set<Socket> conexoes = ConcurrentHashMap.newKeySet();
    private final AtomicInteger clientesConectados = new AtomicInteger();
    private final AtomicInteger sequencia = new AtomicInteger();

    private volatile ServerSocket serverSocket;

    public ServidorBanco(OuvinteServidor ouvinte) {
        this.ouvinte = ouvinte;
    }

    public GerenciadorContas getGerenciador() {
        return gerenciador;
    }

    public int getClientesConectados() {
        return clientesConectados.get();
    }

    public boolean isRodando() {
        ServerSocket ss = serverSocket;
        return ss != null && !ss.isClosed();
    }

    /**
     * Abre a porta e começa a aguardar clientes em uma thread própria.
     * Lança IOException se a porta estiver ocupada.
     */
    public synchronized void iniciar(int porta) throws IOException {
        if (isRodando()) {
            throw new IllegalStateException("O servidor ja esta em execucao.");
        }

        ServerSocket ss = new ServerSocket(porta);
        serverSocket = ss;

        registrar("Servidor aguardando conexoes na porta " + porta);

        Thread aceitador = new Thread(() -> aceitarClientes(ss), "Servidor-Aceitador");
        aceitador.start();

        ouvinte.aoMudarEstado();
    }

    /** Fecha a porta e desconecta os clientes. */
    public synchronized void parar() {
        ServerSocket ss = serverSocket;
        if (ss == null) {
            return;
        }
        serverSocket = null;

        try {
            ss.close(); // faz o accept() da thread aceitadora terminar
        } catch (IOException ignorada) {
        }
        for (Socket cliente : conexoes) {
            try {
                cliente.close(); // faz o readLine() de cada atendimento terminar
            } catch (IOException ignorada) {
            }
        }

        registrar("Servidor parado.");
        ouvinte.aoMudarEstado();
    }

    private void registrar(String mensagem) {
        ouvinte.aoRegistrar(mensagem);
    }

    /** Mantem o servidor aguardando novos clientes; cada um é atendido por uma thread. */
    private void aceitarClientes(ServerSocket ss) {
        try {
            while (!ss.isClosed()) {

                Socket cliente = ss.accept();

                conexoes.add(cliente);
                clientesConectados.incrementAndGet();

                registrar("Novo cliente conectado: " + cliente.getRemoteSocketAddress());
                ouvinte.aoMudarEstado();

                Thread atendimento = new Thread(() -> atenderCliente(cliente),
                        "Cliente-" + sequencia.incrementAndGet());
                atendimento.start();
            }
        } catch (IOException e) {
            if (!ss.isClosed()) {
                registrar("Erro no servidor: " + e.getMessage());
            }
        }
    }

    /** Lê solicitações e devolve uma resposta para cada uma. */
    private void atenderCliente(Socket cliente) {

        String nomeThread = Thread.currentThread().getName();

        try (Socket conexao = cliente;
             BufferedReader entrada = new BufferedReader(
                     new InputStreamReader(conexao.getInputStream()));
             PrintWriter saida = new PrintWriter(
                     conexao.getOutputStream(), true)) {

            String solicitacao;

            // readLine() devolve null quando o cliente encerra a conexao.
            while ((solicitacao = entrada.readLine()) != null) {

                registrar("[" + nomeThread + "] Solicitacao: " + solicitacao);

                String resposta = processarSolicitacao(solicitacao);

                saida.println(resposta);

                registrar("[" + nomeThread + "] Resposta enviada: " + resposta);
                ouvinte.aoMudarEstado(); // o saldo pode ter mudado

                if (solicitacao.trim().equalsIgnoreCase("SAIR")) {
                    break;
                }
            }

        } catch (Exception e) {
            if (isRodando()) {
                registrar("[" + nomeThread + "] Erro ao atender cliente: " + e.getMessage());
            }
        } finally {
            conexoes.remove(cliente);
            clientesConectados.decrementAndGet();
            registrar("[" + nomeThread + "] Cliente desconectado.");
            ouvinte.aoMudarEstado();
        }
    }

    /** Interpreta a solicitação, executa a operação e monta a resposta do protocolo. */
    private String processarSolicitacao(String solicitacao) {

        String[] partes = solicitacao.trim().split(";");
        String comando = partes[0].trim().toUpperCase();

        try {
            switch (comando) {

                case "CONSULTAR": {
                    exigirCampos(partes, 2);
                    int conta = Integer.parseInt(partes[1].trim());
                    double saldo = gerenciador.consultarSaldo(conta);
                    return String.format(Locale.US, "SALDO;%.2f", saldo);
                }

                case "DEPOSITAR": {
                    exigirCampos(partes, 3);
                    int conta = Integer.parseInt(partes[1].trim());
                    double valor = lerValor(partes[2]);
                    gerenciador.depositar(conta, valor);
                    return "OK;DEPOSITO_REALIZADO";
                }

                case "SACAR": {
                    exigirCampos(partes, 3);
                    int conta = Integer.parseInt(partes[1].trim());
                    double valor = lerValor(partes[2]);
                    gerenciador.sacar(conta, valor);
                    return "OK;SAQUE_REALIZADO";
                }

                case "SAIR":
                    return "OK;ATE_LOGO";

                default:
                    return "ERRO;COMANDO_INVALIDO";
            }

        } catch (ContaNaoEncontradaException e) {
            return "ERRO;CONTA_NAO_ENCONTRADA";
        } catch (SaldoInsuficienteException e) {
            return "ERRO;SALDO_INSUFICIENTE";
        } catch (DepositoInvalidoException e) {
            return "ERRO;VALOR_INVALIDO";
        } catch (SQLException e) {
            registrar("Erro de banco de dados: " + e.getMessage());
            return "ERRO;BANCO_INDISPONIVEL";
        } catch (NumberFormatException e) {
            // Numero de conta ou valor que nao e numero (deve vir antes de IllegalArgumentException).
            return "ERRO;FORMATO_INVALIDO";
        } catch (IllegalArgumentException e) {
            // Quantidade de campos diferente da esperada.
            return "ERRO;COMANDO_INVALIDO";
        }
    }

    private static void exigirCampos(String[] partes, int esperado) {
        if (partes.length != esperado) {
            throw new IllegalArgumentException("Quantidade de campos invalida.");
        }
    }

    /** Converte o valor e recusa zero, negativo, NaN ou infinito. */
    private static double lerValor(String texto) throws DepositoInvalidoException {
        double valor = Double.parseDouble(texto.trim());
        if (!Double.isFinite(valor) || valor <= 0) {
            throw new DepositoInvalidoException("Valor invalido.");
        }
        return valor;
    }
}
