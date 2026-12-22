package model;

/**
 *
 * @author CG3038751
 */
public class RegistroTransferencia {
    int id;
    int nOrigem;
    int nDestino;
    double valor;
    double valorTarifa;
    String tipoTarifa;
    String dataTransferencia;

    public RegistroTransferencia(int id, int nOrigem, int nDestino, double valor, double valorTarifa, String tipoTarifa, String dataTransferencia) {
        this.id = id;
        this.nOrigem = nOrigem;
        this.nDestino = nDestino;
        this.valor = valor;
        this.valorTarifa = valorTarifa;
        this.tipoTarifa = tipoTarifa;
        this.dataTransferencia = dataTransferencia;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getnOrigem() {
        return nOrigem;
    }

    public void setnOrigem(int nOrigem) {
        this.nOrigem = nOrigem;
    }

    public int getnDestino() {
        return nDestino;
    }

    public void setnDestino(int nDestino) {
        this.nDestino = nDestino;
    }

    public double getValor() {
        return valor;
    }

    public void setValor(double valor) {
        this.valor = valor;
    }

    public double getValorTarifa() {
        return valorTarifa;
    }

    public void setValorTarifa(double valorTarifa) {
        this.valorTarifa = valorTarifa;
    }

    public String getTipoTarifa() {
        return tipoTarifa;
    }

    public void setTipoTarifa(String tipoTarifa) {
        this.tipoTarifa = tipoTarifa;
    }

    public String getDataTransferencia() {
        return dataTransferencia;
    }

    public void setDataTransferencia(String dataTransferencia) {
        this.dataTransferencia = dataTransferencia;
    }
    
    
}
