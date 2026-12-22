package rede;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Scanner;

/**
 *
 * @author cg3038751
 */
public class Cliente {

    public static void main(String[] args) {

        String endereco = "localhost";
        int porta = 5000;

        if (args.length > 0) {
            endereco = args[0];
        }
        if (args.length > 1) {
            try {
                porta = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                System.out.println("Porta invalida. Usando a porta " + porta);
            }
        }

        try (Scanner teclado = new Scanner(System.in);
             Socket socket = new Socket(endereco, porta);
             BufferedReader entrada = new BufferedReader(
                     new InputStreamReader(socket.getInputStream()));
             PrintWriter saida = new PrintWriter(
                     socket.getOutputStream(), true)) {

            System.out.println("Conectado ao servidor!");

            boolean continuar = true;

            while (continuar) {

                exibirMenu();
                String opcao = teclado.nextLine().trim();

                String solicitacao;

                switch (opcao) {
                    case "1":
                        solicitacao = "CONSULTAR;" + lerCampo(teclado, "Numero da conta: ");
                        break;
                    case "2":
                        solicitacao = "DEPOSITAR;"
                                + lerCampo(teclado, "Numero da conta: ") + ";"
                                + lerValor(teclado, "Valor do deposito: ");
                        break;
                    case "3":
                        solicitacao = "SACAR;"
                                + lerCampo(teclado, "Numero da conta: ") + ";"
                                + lerValor(teclado, "Valor do saque: ");
                        break;
                    case "4":
                        solicitacao = "SAIR";
                        continuar = false;
                        break;
                    default:
                        System.out.println("Opcao invalida.");
                        continue;
                }

                // Envia a solicitacao (uma linha) ao servidor.
                saida.println(solicitacao);

                // Aguarda e apresenta a resposta do servidor.
                String resposta = entrada.readLine();

                if (resposta == null) {
                    System.out.println("O servidor encerrou a conexao.");
                    break;
                }

                System.out.println("Resposta do servidor: " + resposta);
                System.out.println(traduzirResposta(resposta));
            }

        } catch (Exception e) {
            System.out.println("Erro na comunicacao: " + e.getMessage());
        }
    }

    private static void exibirMenu() {
        System.out.println();
        System.out.println("===== BANCO JAVA =====");
        System.out.println();
        System.out.println("1 - Consultar saldo");
        System.out.println("2 - Depositar");
        System.out.println("3 - Sacar");
        System.out.println("4 - Sair");
        System.out.println();
        System.out.print("Escolha uma opcao: ");
    }

    private static String lerCampo(Scanner teclado, String mensagem) {
        System.out.print(mensagem);
        return teclado.nextLine().trim();
    }

    /** Aceita virgula ou ponto; o protocolo usa ponto como separador decimal. */
    private static String lerValor(Scanner teclado, String mensagem) {
        return lerCampo(teclado, mensagem).replace(',', '.');
    }

    /** Apenas apresentacao: transforma a resposta do protocolo em texto para o usuario. */
    private static String traduzirResposta(String resposta) {

        String[] partes = resposta.split(";");
        String tipo = partes[0];
        String detalhe = partes.length > 1 ? partes[1] : "";

        switch (tipo) {
            case "SALDO":
                return "Saldo atual: R$ " + detalhe;
            case "OK":
                switch (detalhe) {
                    case "DEPOSITO_REALIZADO":
                        return "Deposito realizado com sucesso.";
                    case "SAQUE_REALIZADO":
                        return "Saque realizado com sucesso.";
                    case "ATE_LOGO":
                        return "Conexao encerrada. Ate logo!";
                    default:
                        return "Operacao realizada.";
                }
            case "ERRO":
                switch (detalhe) {
                    case "SALDO_INSUFICIENTE":
                        return "Operacao recusada: saldo insuficiente.";
                    case "CONTA_NAO_ENCONTRADA":
                        return "Operacao recusada: conta nao encontrada.";
                    case "VALOR_INVALIDO":
                        return "Operacao recusada: o valor deve ser maior que zero.";
                    case "FORMATO_INVALIDO":
                        return "Operacao recusada: informe apenas numeros.";
                    case "COMANDO_INVALIDO":
                        return "Operacao recusada: solicitacao invalida.";
                    default:
                        return "Erro: " + detalhe;
                }
            default:
                return "Resposta desconhecida do servidor.";
        }
    }
}
