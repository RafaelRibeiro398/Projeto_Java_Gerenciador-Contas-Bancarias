package service;

import dao.ContaDAO;
import exception.SaldoInsuficienteException;
import exception.DepositoInvalidoException;
import model.ContaCorrente;

import java.io.IOException;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 *
 * @author CG3038751
 */
public class ContaService {
    
    private ContaDAO contaDAO;
    
    public ContaService() {
        this.contaDAO = new dao.ContaDAO();
    }
    
    public List<ContaCorrente> lerContas(String caminho) throws IOException {
        List<ContaCorrente> listaContas = new ArrayList<>();
        List<String> linhas = Files.readAllLines(Paths.get(caminho));
        
        for (String linha : linhas) {
            if (linha.trim().isEmpty()) continue;
            
            String[] dados = linha.split(",");
            int numero = Integer.parseInt(dados[0].trim());
            String titular = dados[1].trim();
            double saldo = Double.parseDouble(dados[2].trim());
            
            
            listaContas.add(new ContaCorrente(numero, titular, saldo));
        }
        
        return listaContas;
    }
    
    public void sincronizarTxtParaBanco(List<ContaCorrente> contasTxt) {
        try {
            List<ContaCorrente> contasBD = contaDAO.listar();
            
            List<ContaCorrente> contasParaDeletar = contasBD.stream()
                .filter(contaBD -> contasTxt.stream()
                        .noneMatch(contaTxt -> contaTxt.getNumero() == contaBD.getNumero()))
                .collect(Collectors.toList());
               
            for (ContaCorrente conta : contasParaDeletar) {
                contaDAO.deletar(conta.getNumero());
            }
            
            for (ContaCorrente conta : contasTxt) {
                try {
                    contaDAO.inserir(conta);
                } catch (java.sql.SQLException e) {
                    
                }
            }
            
        } catch (java.sql.SQLException e) {
            System.out.println("Erro grave na sincronização: " + e.getMessage());
        }
    }

    public void sacarValor(ContaCorrente conta, double valor) throws SaldoInsuficienteException {
        conta.sacar(valor);
    }
    
    public void depositarValor(ContaCorrente conta, double valor) throws DepositoInvalidoException{
        conta.depositar(valor);
    }
    
    
    
    public void atualizarContas(List<ContaCorrente> contas, String caminho) throws IOException {
        List<String> linhas = new ArrayList<>();
        
        for (ContaCorrente c : contas) {
            linhas.add(c.getNumero() + ", " + c.getTitular() + ", " + c.getSaldo());
        }
        
        Files.write(Paths.get(caminho), linhas);
    }
    
}
