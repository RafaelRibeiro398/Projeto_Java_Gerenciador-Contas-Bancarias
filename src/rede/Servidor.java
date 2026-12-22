package rede;

import java.io.IOException;

/**
 * Servidor do Gerenciador de Contas Bancárias em Rede (Aula 10) - versão de CONSOLE.
 *
 * Usa o mesmo motor da tela (ServidorBanco): cada cliente conectado é atendido
 * por uma thread própria (Aula 08), enquanto outra thread continua em accept()
 * aguardando novas conexões. O protocolo de aplicação está documentado em ServidorBanco.
 *
 * Para executar: Servidor [porta]   (padrão: 5000)
 */

/**
 *
 * @author cg3038751
 */
public class Servidor {

    private static final int PORTA_PADRAO = 5000;

    public static void main(String[] args) {

        int porta = PORTA_PADRAO;
        if (args.length > 0) {
            try {
                porta = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.out.println("Porta invalida. Usando a porta " + PORTA_PADRAO);
            }
        }

        System.out.println("Iniciando servidor do banco...");

        ServidorBanco servidor = new ServidorBanco(new OuvinteServidor() {
            @Override
            public void aoRegistrar(String mensagem) {
                System.out.println(mensagem);
            }

            @Override
            public void aoMudarEstado() {
                // No console, tudo o que importa já aparece nas mensagens registradas.
            }
        });

        try {
            // A thread aceitadora mantém o programa em execução.
            servidor.iniciar(porta);
        } catch (IOException e) {
            System.out.println("Erro no servidor: " + e.getMessage());
        }
    }
}
