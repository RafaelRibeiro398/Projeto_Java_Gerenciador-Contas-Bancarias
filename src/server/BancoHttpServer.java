package server;

import java.nio.file.Files;
import java.nio.file.Path;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import dao.ContaDAO;
import exception.ContaNaoEncontradaException;
import exception.DepositoInvalidoException;
import exception.SaldoInsuficienteException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import model.ContaCorrente;
import strategy.TarifaStrategy;

/**
 *
 * @author cg3038751
 */

public class BancoHttpServer {

    private final int porta;
    private final ContaDAO contaDAO;
    private final Runnable onDadosAlterados;
    private HttpServer server;

    public BancoHttpServer(int porta, Runnable onDadosAlterados) {
        this.porta = porta;
        this.contaDAO = new ContaDAO();
        this.onDadosAlterados = onDadosAlterados;
    }

    public void iniciar() throws IOException {
        server = HttpServer.create(new InetSocketAddress(porta), 0);
        server.createContext("/", new PainelHtmlHandler());
        server.createContext("/contas", new ContasHandler());
        server.setExecutor(Executors.newFixedThreadPool(4));
        server.start();
        System.out.println("Painel Web ativo em: http://localhost:" + porta + "/");
        System.out.println("Servidor REST ativo em: http://localhost:" + porta + "/contas");
    }

    public void parar() {
        if (server != null) {
            server.stop(0);
        }
    }

    private void notificarAlteracao() {
        if (onDadosAlterados != null) {
            onDadosAlterados.run();
        }
    }
    
    private class PainelHtmlHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();

            // No HttpServer, "/" captura qualquer rota não mapeada;
            // garantimos que apenas "/" ou "/index.html" exibam a página.
            if (!"/".equals(path) && !"/index.html".equals(path)) {
                enviarJson(exchange, 404, erroJson("Rota não encontrada: " + path));
                return;
            }

            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                enviarJson(exchange, 405, erroJson("Use GET para acessar o painel."));
                return;
            }

            Path arquivoHtml = Path.of("src/resources/teste-api.html");
            if (!Files.exists(arquivoHtml)) {
                enviarJson(exchange, 404, erroJson("Arquivo src/resources/teste-api.html não encontrado."));
                return;
            }

            byte[] bytes = Files.readAllBytes(arquivoHtml);
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        }
    }

    private class ContasHandler implements HttpHandler {

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            // Cabeçalhos CORS para permitir testes via navegador/front-end
            exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, POST, DELETE, OPTIONS");
            exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");

            String metodo = exchange.getRequestMethod().toUpperCase();
            if ("OPTIONS".equals(metodo)) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            String path = exchange.getRequestURI().getPath();
            // Remove barra final se houver (ex: /contas/ -> /contas)
            if (path.length() > 1 && path.endsWith("/")) {
                path = path.substring(0, path.length() - 1);
            }

            try {
                // Rota base: /contas
                if ("/contas".equals(path)) {
                    switch (metodo) {
                        case "GET" -> listarTodas(exchange);
                        case "POST" -> criarConta(exchange);
                        default -> enviarJson(exchange, 405, erroJson("Método não permitido para /contas"));
                    }
                    return;
                }

                // Rota de transferência: /contas/transferir
                if ("/contas/transferir".equals(path)) {
                    if ("POST".equals(metodo)) {
                        transferir(exchange);
                    } else {
                        enviarJson(exchange, 405, erroJson("Use POST para /contas/transferir"));
                    }
                    return;
                }

                // Rotas com parâmetro de número: /contas/{numero} ou /contas/{numero}/{acao}
                String[] partes = path.split("/");
                if (partes.length == 3 && "contas".equals(partes[1])) {
                    int numero = Integer.parseInt(partes[2]);
                    switch (metodo) {
                        case "GET" -> buscarPorNumero(exchange, numero);
                        case "DELETE" -> deletarConta(exchange, numero);
                        default -> enviarJson(exchange, 405, erroJson("Método não permitido para /contas/{numero}"));
                    }
                    return;
                }

                if (partes.length == 4 && "contas".equals(partes[1]) && "POST".equals(metodo)) {
                    int numero = Integer.parseInt(partes[2]);
                    String acao = partes[3];
                    switch (acao) {
                        case "depositar" -> depositar(exchange, numero);
                        case "sacar" -> sacar(exchange, numero);
                        default -> enviarJson(exchange, 404, erroJson("Operação desconhecida: " + acao));
                    }
                    return;
                }

                enviarJson(exchange, 404, erroJson("Endpoint não encontrado: " + path));

            } catch (NumberFormatException ex) {
                enviarJson(exchange, 400, erroJson("Número de conta ou valor numérico inválido."));
            } catch (ContaNaoEncontradaException ex) {
                enviarJson(exchange, 404, erroJson(ex.getMessage()));
            } catch (SaldoInsuficienteException | DepositoInvalidoException | IllegalArgumentException ex) {
                enviarJson(exchange, 400, erroJson(ex.getMessage()));
            } catch (SQLException ex) {
                enviarJson(exchange, 500, erroJson("Erro no banco de dados: " + ex.getMessage()));
            } catch (Exception ex) {
                enviarJson(exchange, 500, erroJson("Erro interno no servidor: " + ex.getMessage()));
            }
        }

        private void listarTodas(HttpExchange exchange) throws SQLException, IOException {
            List<ContaCorrente> contas = contaDAO.listar();
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < contas.size(); i++) {
                if (i > 0) sb.append(",");
                sb.append(contaParaJson(contas.get(i)));
            }
            sb.append("]");
            enviarJson(exchange, 200, sb.toString());
        }

        private void buscarPorNumero(HttpExchange exchange, int numero) throws SQLException, IOException {
            ContaCorrente conta = contaDAO.buscarPorNumero(numero);
            if (conta == null) {
                enviarJson(exchange, 404, erroJson("Conta " + numero + " não encontrada."));
                return;
            }
            enviarJson(exchange, 200, contaParaJson(conta));
        }

        private void criarConta(HttpExchange exchange) throws SQLException, IOException {
            String body = lerCorpo(exchange);
            int numero = Integer.parseInt(extrairCampoJson(body, "numero"));
            String titular = extrairCampoJson(body, "titular");
            double saldo = Double.parseDouble(extrairCampoJson(body, "saldo"));

            if (titular.isBlank()) {
                throw new IllegalArgumentException("O campo 'titular' é obrigatório.");
            }
            if (contaDAO.buscarPorNumero(numero) != null) {
                enviarJson(exchange, 409, erroJson("Já existe uma conta cadastrada com o número " + numero));
                return;
            }

            ContaCorrente nova = new ContaCorrente(numero, titular, saldo);
            contaDAO.inserir(nova);
            notificarAlteracao();

            enviarJson(exchange, 201, contaParaJson(nova));
        }

        private void deletarConta(HttpExchange exchange, int numero) throws SQLException, IOException {
            ContaCorrente existente = contaDAO.buscarPorNumero(numero);
            if (existente == null) {
                enviarJson(exchange, 404, erroJson("Conta " + numero + " não encontrada para exclusão."));
                return;
            }
            contaDAO.deletar(numero);
            notificarAlteracao();
            enviarJson(exchange, 200, "{\"mensagem\":\"Conta " + numero + " removida com sucesso.\"}");
        }

        private void depositar(HttpExchange exchange, int numero)
                throws SQLException, IOException, DepositoInvalidoException, ContaNaoEncontradaException {
            String body = lerCorpo(exchange);
            double valor = Double.parseDouble(extrairCampoJson(body, "valor"));

            double novoSaldo = contaDAO.depositar(numero, valor);
            notificarAlteracao();

            enviarJson(exchange, 200, String.format(Locale.US,
                    "{\"numero\":%d,\"operacao\":\"deposito\",\"valor\":%.2f,\"novoSaldo\":%.2f}",
                    numero, valor, novoSaldo));
        }

        private void sacar(HttpExchange exchange, int numero)
                throws SQLException, IOException, SaldoInsuficienteException, ContaNaoEncontradaException {
            String body = lerCorpo(exchange);
            double valor = Double.parseDouble(extrairCampoJson(body, "valor"));

            double novoSaldo = contaDAO.sacar(numero, valor);
            notificarAlteracao();

            enviarJson(exchange, 200, String.format(Locale.US,
                    "{\"numero\":%d,\"operacao\":\"saque\",\"valor\":%.2f,\"novoSaldo\":%.2f}",
                    numero, valor, novoSaldo));
        }

        private void transferir(HttpExchange exchange)
                throws SQLException, IOException, ContaNaoEncontradaException, SaldoInsuficienteException, DepositoInvalidoException {
            String body = lerCorpo(exchange);
            int origem = Integer.parseInt(extrairCampoJson(body, "origem"));
            int destino = Integer.parseInt(extrairCampoJson(body, "destino"));
            double valor = Double.parseDouble(extrairCampoJson(body, "valor"));

            String tarifaStr = extrairCampoOpcionalJson(body, "tarifa");
            TarifaStrategy tarifa = (tarifaStr == null || tarifaStr.isBlank())
                    ? TarifaStrategy.FIXA
                    : TarifaStrategy.valueOf(tarifaStr.toUpperCase());

            if (origem == destino) {
                throw new IllegalArgumentException("As contas de origem e destino devem ser diferentes.");
            }

            double valorTarifa = contaDAO.transferir(origem, destino, valor, tarifa);
            notificarAlteracao();

            enviarJson(exchange, 200, String.format(Locale.US,
                    "{\"origem\":%d,\"destino\":%d,\"valor\":%.2f,\"tarifaAplicada\":\"%s\",\"valorTarifa\":%.2f}",
                    origem, destino, valor, tarifa.name(), valorTarifa));
        }
    }

    // --- Utilitários JSON e HTTP ---

    private String lerCorpo(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private void enviarJson(HttpExchange exchange, int statusCode, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private String contaParaJson(ContaCorrente c) {
        String titularEscapado = c.getTitular().replace("\\", "\\\\").replace("\"", "\\\"");
        return String.format(Locale.US,
                "{\"numero\":%d,\"titular\":\"%s\",\"saldo\":%.2f}",
                c.getNumero(), titularEscapado, c.getSaldo());
    }

    private String erroJson(String mensagem) {
        String msgEscapada = mensagem.replace("\\", "\\\\").replace("\"", "\\\"");
        return "{\"erro\":\"" + msgEscapada + "\"}";
    }

    private String extrairCampoJson(String json, String campo) {
        String valor = extrairCampoOpcionalJson(json, campo);
        if (valor == null) {
            throw new IllegalArgumentException("Campo obrigatório ausente no JSON: '" + campo + "'");
        }
        return valor;
    }

    private String extrairCampoOpcionalJson(String json, String campo) {
        if (json == null || json.isBlank()) return null;
        // Aceita tanto "campo": "valor" quanto "campo": 123.45
        Pattern pattern = Pattern.compile("\"" + campo + "\"\\s*:\\s*(?:\"([^\"]*)\"|([-0-9.]+))");
        Matcher matcher = pattern.matcher(json);
        if (matcher.find()) {
            return matcher.group(1) != null ? matcher.group(1) : matcher.group(2);
        }
        return null;
    }

    // Permite executar o servidor de forma independente, se necessário
    public static void main(String[] args) throws IOException {
        BancoHttpServer servidor = new BancoHttpServer(8080, null);
        servidor.iniciar();
    }
}