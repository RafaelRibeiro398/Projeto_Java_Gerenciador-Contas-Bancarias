package model;

import exception.DepositoInvalidoException;
import exception.SaldoInsuficienteException;


/**
 *
 * @author CG3038751
 */
public class ContaCorrente extends Conta{

    public ContaCorrente(int numero, String titular, double saldo) {
        super(numero, titular, saldo);
    }

    @Override
    public synchronized void sacar(double valor) throws SaldoInsuficienteException {
        if (valor <= 0) {
            throw new SaldoInsuficienteException("Valor de saque deve ser maior do que zero.");
        }
        if (valor > saldo) {
            throw new SaldoInsuficienteException("Saldo insuficiente para saque.");
        }
        saldo -= valor;
    }

    @Override
    public synchronized void depositar(double valor) throws DepositoInvalidoException{
        if (valor <= 0) {
            throw new DepositoInvalidoException("Valor de deposito deve maior do que zero.");
        }
        saldo += valor;
        /*if(valor > 0){
            saldo += valor;
        }*/
    }
    
    
}
