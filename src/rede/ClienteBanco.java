package rede;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;

/**
 *
 * @author cg3038751
 */
public class ClienteBanco {

    private static final int TEMPO_LIMITE_CONEXAO_MS = 3000;

    private Socket socket;
    private BufferedReader entrada;
    private PrintWriter saida;

    public synchronized boolean isConectado() {
        return socket != null && socket.isConnected() && !socket.isClosed();
    }

    /** Abre a conexão com o servidor. Lança IOException se ele não estiver acessível. */
    public synchronized void conectar(String endereco, int porta) throws IOException {
        fechar();

        Socket novo = new Socket();
        try {
            novo.connect(new InetSocketAddress(endereco, porta), TEMPO_LIMITE_CONEXAO_MS);
            entrada = new BufferedReader(new InputStreamReader(novo.getInputStream()));
            saida = new PrintWriter(novo.getOutputStream(), true);
            socket = novo;
        } catch (IOException e) {
            try {
                novo.close();
            } catch (IOException ignorada) {
            }
            throw e;
        }
    }

    /** Envia uma solicitação (uma linha) e devolve a resposta do servidor (uma linha). */
    public synchronized String enviar(String solicitacao) throws IOException {
        if (!isConectado()) {
            throw new IOException("Nao ha conexao com o servidor.");
        }

        saida.println(solicitacao);
        if (saida.checkError()) {
            throw new IOException("Falha ao enviar a solicitacao.");
        }

        String resposta = entrada.readLine();
        if (resposta == null) {
            throw new IOException("O servidor encerrou a conexao.");
        }
        return resposta;
    }

    /** Fecha a conexão (pode ser chamado várias vezes). */
    public synchronized void fechar() {
        if (socket != null) {
            try {
                socket.close();
            } catch (IOException ignorada) {
            }
        }
        socket = null;
        entrada = null;
        saida = null;
    }

    /** A resposta é um erro do protocolo (ERRO;...)? */
    public static boolean isErro(String resposta) {
        return resposta != null && resposta.startsWith("ERRO");
    }

    /** Apenas apresentação: transforma a resposta do protocolo em texto para o usuário. */
    public static String traduzirResposta(String resposta) {

        String[] partes = resposta.split(";");
        String tipo = partes[0];
        String detalhe = partes.length > 1 ? partes[1] : "";

        switch (tipo) {
            case "SALDO":
                return "Saldo atual: R$ " + detalhe;
            case "OK":
                switch (detalhe) {
                    case "DEPOSITO_REALIZADO":
                        return "Depósito realizado com sucesso.";
                    case "SAQUE_REALIZADO":
                        return "Saque realizado com sucesso.";
                    case "ATE_LOGO":
                        return "Conexão encerrada. Até logo!";
                    default:
                        return "Operação realizada.";
                }
            case "ERRO":
                switch (detalhe) {
                    case "SALDO_INSUFICIENTE":
                        return "Operação recusada: saldo insuficiente.";
                    case "CONTA_NAO_ENCONTRADA":
                        return "Operação recusada: conta não encontrada.";
                    case "VALOR_INVALIDO":
                        return "Operação recusada: o valor deve ser maior que zero.";
                    case "FORMATO_INVALIDO":
                        return "Operação recusada: informe apenas números.";
                    case "COMANDO_INVALIDO":
                        return "Operação recusada: solicitação inválida.";
                    case "BANCO_INDISPONIVEL":
                        return "Operação não realizada: banco de dados indisponível no servidor.";
                    default:
                        return "Erro: " + detalhe;
                }
            default:
                return "Resposta desconhecida do servidor.";
        }
    }
}
