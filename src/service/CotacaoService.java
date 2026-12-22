package service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import model.Cotacao;

public class CotacaoService {

    private static final String URL_API = "https://economia.awesomeapi.com.br/last/USD-BRL,EUR-BRL,JPY-BRL";
    private final HttpClient httpClient;

    public CotacaoService() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public List<Cotacao> buscarCotacoes() throws IOException, InterruptedException {
        HttpRequest requisicao = HttpRequest.newBuilder()
                .uri(URI.create(URL_API))
                .timeout(Duration.ofSeconds(10))
                .header("Accept", "application/json")
                .GET()
                .build();

        HttpResponse<String> resposta = httpClient.send(
                requisicao,
                HttpResponse.BodyHandlers.ofString()
        );

        int status = resposta.statusCode();
        if (status != 200) {
            throw new IOException("A API retornou status HTTP inesperado: " + status);
        }

        String json = resposta.body();
        if (json == null || json.isBlank()) {
            throw new IOException("Resposta vazia recebida do servidor de cotações.");
        }

        List<Cotacao> cotacoes = new ArrayList<>();
        cotacoes.add(extrairMoeda(json, "USDBRL", "USD", "Dólar Americano"));
        cotacoes.add(extrairMoeda(json, "EURBRL", "EUR", "Euro"));
        cotacoes.add(extrairMoeda(json, "JPYBRL", "JPY", "Iene Japonês"));

        return cotacoes;
    }

    private Cotacao extrairMoeda(String json, String chaveRaiz, String codigo, String nomeAmigavel) throws IOException {
        Pattern blocoPattern = Pattern.compile("\"" + chaveRaiz + "\"\\s*:\\s*\\{([^}]*)\\}");
        Matcher blocoMatcher = blocoPattern.matcher(json);

        if (!blocoMatcher.find()) {
            throw new IOException("Dados da moeda " + codigo + " não encontrados no JSON.");
        }

        String conteudoObjeto = blocoMatcher.group(1);

        try {
            double compra = Double.parseDouble(extrairCampo(conteudoObjeto, "bid"));
            double venda = Double.parseDouble(extrairCampo(conteudoObjeto, "ask"));
            double variacao = Double.parseDouble(extrairCampo(conteudoObjeto, "pctChange"));
            String dataHora = extrairCampo(conteudoObjeto, "create_date");

            return new Cotacao(codigo, nomeAmigavel, compra, venda, variacao, dataHora);
        } catch (NumberFormatException ex) {
            throw new IOException("Formato numérico inválido no JSON para " + codigo, ex);
        }
    }

    private String extrairCampo(String objetoJson, String campo) throws IOException {
        Pattern campoPattern = Pattern.compile("\"" + campo + "\"\\s*:\\s*\"([^\"]+)\"");
        Matcher matcher = campoPattern.matcher(objetoJson);
        if (!matcher.find()) {
            throw new IOException("Campo '" + campo + "' ausente na resposta JSON.");
        }
        return matcher.group(1);
    }
}