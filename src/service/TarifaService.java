package service;

import model.ContaCorrente;
import strategy.TarifaStrategy;
import exception.SaldoInsuficienteException;

/**
 *
 * @author cg3038751
 */
public class TarifaService {
    /**
     * @param conta
     * @param estrategia
     * @param valorTransferencia
     * @return 
     */
    
    public double calcularValorDaTarifa(ContaCorrente conta, TarifaStrategy estrategia, double valorTransferencia) {
        return estrategia.calcular(conta.getSaldo(), valorTransferencia);
    }
    
    public void cobrarTarifa(ContaCorrente conta, double valorTarifa) throws SaldoInsuficienteException {
        conta.sacar(valorTarifa);
    
    }
    
    /*public void cobrarTarifaMensal() throws exception.SaldoInsuficienteException {
        // A conta delega o cálculo para a estratégia que ela possui guardada
        double valor = this.estrategiaTarifa.calcularTarifa(this.saldo);
        if (valor > 0) {
            this.sacar(valor);
        }
    }*/

}
