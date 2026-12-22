package model;

public class Cotacao {
    private final String codigo;
    private final String nome;
    private final double valorCompra;
    private final double valorVenda;
    private final double variacaoPercentual;
    private final String dataAtualizacao;

    public Cotacao(String codigo, String nome, double valorCompra, double valorVenda, double variacaoPercentual, String dataAtualizacao) {
        this.codigo = codigo;
        this.nome = nome;
        this.valorCompra = valorCompra;
        this.valorVenda = valorVenda;
        this.variacaoPercentual = variacaoPercentual;
        this.dataAtualizacao = dataAtualizacao;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNome() {
        return nome;
    }

    public double getValorCompra() {
        return valorCompra;
    }

    public double getValorVenda() {
        return valorVenda;
    }

    public double getVariacaoPercentual() {
        return variacaoPercentual;
    }

    public String getDataAtualizacao() {
        return dataAtualizacao;
    }
}