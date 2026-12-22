package model;

/**
 *
 * @author CG3038751
 */
import exception.SaldoInsuficienteException;
import exception.DepositoInvalidoException;

public abstract class Conta {
    int numero;
    String titular;
    double saldo;

    public Conta(int numero, String titular, double saldo) {
        this.numero = numero;
        this.titular = titular;
        this.saldo = saldo;
    }
    
    public abstract void depositar(double valor) throws DepositoInvalidoException;
    
    public abstract void sacar(double valor) throws SaldoInsuficienteException;
    
    public void ImprimirDados(){
        System.out.println("Conta nº: " + numero);
        System.out.println("Titular: " + titular);
        System.out.println("Saldo: R$ " + String.format("%.2f", saldo));
    }
    
    public int getNumero() {
        return numero;
    }

    public void setNumero(int numero) {
        this.numero = numero;
    }

    public String getTitular() {
        return titular;
    }

    public void setTitular(String titular) {
        this.titular = titular;
    }

    public synchronized double getSaldo() {
        return saldo;
    }

    public synchronized void setSaldo(double saldo) {
        this.saldo = saldo;
    }
    
}
