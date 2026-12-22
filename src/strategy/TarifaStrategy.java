package strategy;

/**
 *
 * @author cg3038751
 */
public enum TarifaStrategy {
    
    FIXA {
        // FIXA – aplica R$ 5,00 fixo
        @Override
        public double calcular(double saldo, double valorTransferencia) {
            return 5.00;
        }
    },
    
    PERCENTUAL {
        // PERCENTUAL – aplica 1% do valor
        @Override
        public double calcular(double saldo, double valorTransferencia) {
            return valorTransferencia * 0.01;
        }
    },
    
    ISENTA {
        // ISENTA – não aplica tarifa
        @Override
        public double calcular(double saldo, double valorTransferencia) {
            return 0.00;
        }
    };

    public abstract double calcular(double saldo, double valorTransferencia);
}
