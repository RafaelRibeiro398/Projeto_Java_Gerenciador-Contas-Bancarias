/**
 * Author:  CG3038751
 * Created: 15 de set. de 2026
 */

DROP DATABASE IF EXISTS banco_digital;
CREATE DATABASE banco_digital;
USE banco_digital;

CREATE TABLE contas (
    numero INT PRIMARY KEY,
    titular VARCHAR(100) NOT NULL,
    saldo DECIMAL(10,2) NOT NULL DEFAULT 0.00
);

CREATE TABLE transferencias (
    id INT PRIMARY KEY AUTO_INCREMENT,
    nOrigem INT NOT NULL,
    nDestino INT NOT NULL,
    valor DECIMAL(10,2) NOT NULL,
    valorTarifa DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    tipoTarifa VARCHAR(50) NOT NULL,
    dataTransferencia DATETIME NOT NULL,
    CONSTRAINT fk_transf_origem FOREIGN KEY (nOrigem) REFERENCES contas(numero),
    CONSTRAINT fk_transf_destino FOREIGN KEY (nDestino) REFERENCES contas(numero)
);

INSERT INTO contas (numero, titular, saldo) VALUES
(1001, 'Ana', 1000.00),
(1002, 'Bruno', 500.00),
(1003, 'Carla', 2000.00);

