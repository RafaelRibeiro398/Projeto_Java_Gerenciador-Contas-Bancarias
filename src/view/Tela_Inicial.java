package view;

import exception.SaldoInsuficienteException;
import exception.DepositoInvalidoException;

import model.ContaCorrente;
import model.Cotacao;
import exception.ContaNaoEncontradaException;
import service.ContaService;
import service.CotacaoService;
import service.TarifaService;
import dao.ContaDAO;

import java.awt.Color;
import java.io.IOException;
import java.sql.SQLException;
import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
import java.util.List;
import javax.swing.table.DefaultTableModel;
import java.util.stream.Collectors;
import java.util.Comparator;
import strategy.TarifaStrategy;

import server.BancoHttpServer;
import javax.swing.SwingUtilities;

/**
 *
 * @author CG3038751
 */
public class Tela_Inicial extends javax.swing.JFrame {

    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(Tela_Inicial.class.getName());
    
    private ContaDAO contaDAO;
    private List<ContaCorrente> listaContas;
    private ContaCorrente contaAtual; 
    private ContaService contaService;
    private TarifaService tarifaService;
    private CotacaoService cotacaoService;
    private List<Cotacao> ultimasCotacoes;
    private BancoHttpServer httpServer;
    int nConta = 0;

    /**
     * Creates new form Tela_Inicial
     * @throws java.sql.SQLException
     */
    public Tela_Inicial() throws SQLException {
        initComponents();
        carregarDados();
        iniciarServidorRest();
    }

    private void carregarDados() throws SQLException {
        contaService = new ContaService();
        tarifaService = new TarifaService();
        contaDAO = new ContaDAO();
        cotacaoService = new CotacaoService();
        atualizarCotacoesAsync(false);
        try {
            //this.listaContas = contaService.lerContas("src/resources/contas.txt");
            
            //contaService.sincronizarTxtParaBanco(this.listaContas);
            
            this.listaContas = contaDAO.listar();
            
            if (!listaContas.isEmpty()) {
                this.contaAtual = listaContas.get(nConta);
                exibirConta(contaAtual);
                listarContas();
            } else {
                box_titular.setText("Nenhuma conta cadastrada.");
            }

        } catch (SQLException e) {
            box_titular.setText("Banco de Dados Vazio, Tente sincronizar pelo botão!");
        }
    }
    
    private void iniciarServidorRest() {
        if (httpServer != null) return;
        try {
            httpServer = new BancoHttpServer(8080, () -> SwingUtilities.invokeLater(() -> {
                try {
                    sincronizarListaComBanco();
                    listarContas();
                    contaService.atualizarContas(listaContas, "src/resources/contasAtualizada.txt");
                } catch (IOException | SQLException ex) {
                    logger.log(java.util.logging.Level.WARNING, "Erro ao sincronizar tela após requisição REST", ex);
                }
            }));
            httpServer.iniciar();
        } catch (IOException ex) {
            logger.log(java.util.logging.Level.SEVERE, "Não foi possível iniciar o servidor REST na porta 8080", ex);
        }
    }
    
    private void exibirConta(ContaCorrente conta) {
        box_numero.setText(String.valueOf(conta.getNumero()));
        box_titular.setText(conta.getTitular());
        box_saldo.setText("R$ " + String.format("%.2f", conta.getSaldo()));
        box_ContaAtual.setText(String.valueOf(conta.getNumero()));
        if (ultimasCotacoes != null) {
            preencherTabelaCotacoes(ultimasCotacoes);
        }
    }
    
    private void listarContas() {
        preencherTabela(this.listaContas);
    }
    
    /**
     * Recarrega do banco os saldos de TODAS as contas da lista (e da conta atual),
     * pois o servidor pode ter alterado qualquer uma delas. Isso garante que os
     * arquivos .txt e a tela reflitam sempre o que realmente está no banco.
     */
    private void sincronizarListaComBanco() throws SQLException {
        List<ContaCorrente> doBanco = contaDAO.listar();
        listaContas.clear();
        listaContas.addAll(doBanco);
        
        if (listaContas.isEmpty()) {
            contaAtual = null;
            return;
        }
        // Mantém a conta que o usuário estava vendo (se ainda existir).
        int numeroAtual = contaAtual != null ? contaAtual.getNumero() : -1;
        int indice = 0;
        for (int i = 0; i < listaContas.size(); i++) {
            if (listaContas.get(i).getNumero() == numeroAtual) {
                indice = i;
                break;
            }
        }
        nConta = indice;
        contaAtual = listaContas.get(indice);
        exibirConta(contaAtual);
    }
    
    /** Atualiza a conta mostrada com o saldo atual do banco (pode ter mudado no servidor). */
    private void atualizarContaAtualDoBanco() {
        if (contaAtual == null) return;
        try {
            ContaCorrente doBanco = contaDAO.buscarPorNumero(contaAtual.getNumero());
            if (doBanco != null) {
                contaAtual.setTitular(doBanco.getTitular());
                contaAtual.setSaldo(doBanco.getSaldo());
            }
        } catch (SQLException ex) {
            logger.log(java.util.logging.Level.WARNING, "Não foi possível atualizar a conta do banco", ex);
        }
        exibirConta(contaAtual);
    }
    
    private void preencherTabela(List<ContaCorrente> contas) {
        if (contas == null) return;
        
        DefaultTableModel modelo = (DefaultTableModel) tab_Contas.getModel();
        modelo.setNumRows(0);

        for (ContaCorrente c : contas) {
            modelo.addRow(new Object[]{
                c.getNumero(),
                c.getTitular(),
                c.getSaldo()
            });
        }
    }
    
    private void filtrarContas(int opcao) {
        
        switch (opcao) {
            case 0 -> {
                // Filtrar contas com saldo > 10000
                Filter_1 f1 = new Filter_1(this, true, listaContas);
                f1.setLocationRelativeTo(this);
                f1.setVisible(true);
            }
            case 1 -> {
                //Calcular saldo total
                Filter_2 f2 = new Filter_2(this, true, listaContas);
                f2.setLocationRelativeTo(this);
                f2.setVisible(true);
            }
            case 2 -> {
                //Agrupar contas por faixa de saldo: <5000, 5001-10000, >10000
                Filter_3 f3 = new Filter_3(this, true, listaContas);
                f3.setLocationRelativeTo(this);
                f3.setVisible(true);
            }
            case 3 -> {
                //Contas com saldo maior que R$5.000 e de Número da conta par
                Filter_4 f4 = new Filter_4(this, true, listaContas);
                f4.setLocationRelativeTo(this);
                f4.setVisible(true);
            }
        }
    }
    
    private void ordenarContas(int opcao) {
        if (listaContas == null || listaContas.isEmpty()) return;

        Comparator<ContaCorrente> ordem = null;
        
        switch (opcao) {
            case 0 -> 
                //Ordenar por saldo descrecente
                ordem = (c1, c2) -> Double.compare(c2.getSaldo(), c1.getSaldo());
            case 1 -> 
                //Ordenar por nome em ordem alfabética
                ordem = (c1, c2) -> c1.getTitular().compareToIgnoreCase(c2.getTitular());
        }
        
        if (ordem == null) return;
       
        List<ContaCorrente> listaOrdenada = listaContas.stream()
                .sorted(ordem)
                .collect(Collectors.toList());
 
        preencherTabela(listaOrdenada);
    }

    private void atualizarCotacoesAsync(boolean exibirErroPopup) {
        btn_AtualizarCotacao.setEnabled(false);
        txt_StatusCotacao.setText("Consultando API externa...");

        SwingWorker<List<Cotacao>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Cotacao> doInBackground() throws Exception {
                return cotacaoService.buscarCotacoes();
            }

            @Override
            protected void done() {
                btn_AtualizarCotacao.setEnabled(true);
                try {
                    ultimasCotacoes = get();
                    preencherTabelaCotacoes(ultimasCotacoes);
                    if (!ultimasCotacoes.isEmpty()) {
                        txt_StatusCotacao.setText("Atualizado em: " + ultimasCotacoes.get(0).getDataAtualizacao());
                    }
                } catch (Exception ex) {
                    Throwable causa = ex.getCause() != null ? ex.getCause() : ex;
                    txt_StatusCotacao.setText("Falha ao consultar cotações.");
                    if (exibirErroPopup) {
                        JOptionPane.showMessageDialog(
                                Tela_Inicial.this,
                                "Não foi possível obter as cotações:\n" + causa.getMessage(),
                                "Erro de Comunicação HTTP",
                                JOptionPane.ERROR_MESSAGE
                        );
                    }
                }
            }
        };
        worker.execute();
    }

    private void preencherTabelaCotacoes(List<Cotacao> cotacoes) {
        DefaultTableModel modelo = (DefaultTableModel) tab_Cotacoes.getModel();
        modelo.setNumRows(0);

        double saldoAtual = (contaAtual != null) ? contaAtual.getSaldo() : 0.0;

        for (Cotacao c : cotacoes) {
            String formatoMoeda = c.getCodigo().equals("JPY") ? "R$ %.4f" : "R$ %.2f";
            double saldoConvertido = (c.getValorVenda() > 0) ? (saldoAtual / c.getValorVenda()) : 0.0;

            modelo.addRow(new Object[]{
                c.getNome() + " (" + c.getCodigo() + ")",
                String.format(formatoMoeda, c.getValorCompra()),
                String.format(formatoMoeda, c.getValorVenda()),
                String.format("%.2f%%", c.getVariacaoPercentual()),
                String.format("%s %.2f", c.getCodigo(), saldoConvertido)
            });
        }
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        Tela_Contas = new javax.swing.JDialog();
        jScrollPane1 = new javax.swing.JScrollPane();
        tab_Contas = new javax.swing.JTable();
        jLabel3 = new javax.swing.JLabel();
        box_Filtro = new javax.swing.JComboBox<>();
        jPanel1 = new javax.swing.JPanel();
        txt_ContaAtual = new javax.swing.JLabel();
        box_ContaAtual = new javax.swing.JTextField();
        txt_AvancarLista = new javax.swing.JLabel();
        btn_ContaProxima = new javax.swing.JButton();
        txt_VoltarLista = new javax.swing.JLabel();
        btn_ContaAnterior = new javax.swing.JButton();
        btn_Filtrar = new javax.swing.JButton();
        jLabel4 = new javax.swing.JLabel();
        jLabel5 = new javax.swing.JLabel();
        box_Ordem = new javax.swing.JComboBox<>();
        btn_Ordem = new javax.swing.JButton();
        Tela_Principal = new javax.swing.JPanel();
        PainelDivisor = new javax.swing.JTabbedPane();
        Painel_Sacar = new javax.swing.JPanel();
        txt_ValorSaque = new javax.swing.JLabel();
        box_ValorSaque = new javax.swing.JSpinner();
        btn_Sacar = new javax.swing.JButton();
        Painel_Depositar = new javax.swing.JPanel();
        txt_ValorDeposito = new javax.swing.JLabel();
        box_ValorDeposito = new javax.swing.JSpinner();
        btn_Depositar = new javax.swing.JButton();
        Painel_Transacao = new javax.swing.JPanel();
        txt_ContaTransferir = new javax.swing.JLabel();
        box_ContaTransferir = new javax.swing.JTextField();
        box_ValorTransferirReceber = new javax.swing.JSpinner();
        box_ContaReceber = new javax.swing.JTextField();
        txt_ContaReceber = new javax.swing.JLabel();
        btn_Transferir = new javax.swing.JButton();
        jLabel7 = new javax.swing.JLabel();
        txt_ContaTarifa = new javax.swing.JLabel();
        box_ContaTarifa = new javax.swing.JComboBox<>();
        btn_RegistroTransferencia = new javax.swing.JButton();
        Painel_AddConta = new javax.swing.JPanel();
        txt_CadastroTitular = new javax.swing.JLabel();
        box_CadastroTitular = new javax.swing.JTextField();
        txt_CadastroNumero = new javax.swing.JLabel();
        box_CadastroNumero = new javax.swing.JTextField();
        txt_CadastroSaldo = new javax.swing.JLabel();
        box_CadastroSaldo = new javax.swing.JTextField();
        jLabel1 = new javax.swing.JLabel();
        btn_Cadastrar = new javax.swing.JButton();
        Painel_DelConta = new javax.swing.JPanel();
        txt_DeletarNumero = new javax.swing.JLabel();
        box_DeletarNumero = new javax.swing.JTextField();
        btn_Deletar = new javax.swing.JButton();
        Painel_Cotacoes = new javax.swing.JPanel();
        txt_TituloCotacoes = new javax.swing.JLabel();
        txt_StatusCotacao = new javax.swing.JLabel();
        jScrollPane2 = new javax.swing.JScrollPane();
        tab_Cotacoes = new javax.swing.JTable();
        btn_AtualizarCotacao = new javax.swing.JButton();
        PainelPrincipal = new javax.swing.JPanel();
        txt_titular = new javax.swing.JLabel();
        box_titular = new javax.swing.JTextField();
        txt_numero = new javax.swing.JLabel();
        box_numero = new javax.swing.JTextField();
        txt_saldo = new javax.swing.JLabel();
        box_saldo = new javax.swing.JTextField();
        jLabel2 = new javax.swing.JLabel();
        btn_Contas = new javax.swing.JButton();
        jLabel6 = new javax.swing.JLabel();
        btn_Atendimento = new javax.swing.JButton();
        btn_Servidor = new javax.swing.JButton();
        jLabel8 = new javax.swing.JLabel();

        tab_Contas.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tab_Contas.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Nº Conta", "Nome Titular", "Saldo", "Tarifa"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.Integer.class, java.lang.String.class, java.lang.Double.class, java.lang.String.class
            };
            boolean[] canEdit = new boolean [] {
                false, false, false, false
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        jScrollPane1.setViewportView(tab_Contas);

        jLabel3.setFont(new java.awt.Font("Segoe UI", 1, 21)); // NOI18N
        jLabel3.setText("Tabela de Contas Cadastradas:");

        box_Filtro.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        box_Filtro.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Filtrar contas com saldo > 10000", "Calcular saldo total", "Agrupar contas por faixa de saldo", "Filtrar contas com saldo > 5000 e com Nº Conta Par" }));
        box_Filtro.setSelectedIndex(-1);
        box_Filtro.addActionListener(this::box_FiltroActionPerformed);

        jPanel1.setBackground(new java.awt.Color(230, 230, 252));
        jPanel1.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 2, true));

        txt_ContaAtual.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txt_ContaAtual.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        txt_ContaAtual.setText("Conta Atual (Nº):");

        box_ContaAtual.setEditable(false);
        box_ContaAtual.setBackground(new java.awt.Color(51, 255, 255));
        box_ContaAtual.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        box_ContaAtual.setForeground(new java.awt.Color(255, 0, 0));
        box_ContaAtual.setHorizontalAlignment(javax.swing.JTextField.CENTER);
        box_ContaAtual.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 2, true));
        box_ContaAtual.setFocusable(false);

        txt_AvancarLista.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txt_AvancarLista.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        txt_AvancarLista.setText("Avançar na lista");

        btn_ContaProxima.setBackground(new java.awt.Color(255, 204, 153));
        btn_ContaProxima.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        btn_ContaProxima.setText("-->");
        btn_ContaProxima.setFocusable(false);
        btn_ContaProxima.addActionListener(this::btn_ContaProximaActionPerformed);

        txt_VoltarLista.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txt_VoltarLista.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        txt_VoltarLista.setText("Voltar na lista");

        btn_ContaAnterior.setBackground(new java.awt.Color(255, 204, 153));
        btn_ContaAnterior.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        btn_ContaAnterior.setText("<--");
        btn_ContaAnterior.setFocusable(false);
        btn_ContaAnterior.addActionListener(this::btn_ContaAnteriorActionPerformed);

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addGap(6, 6, 6)
                        .addComponent(txt_ContaAtual, javax.swing.GroupLayout.PREFERRED_SIZE, 107, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addGap(12, 12, 12)
                        .addComponent(box_ContaAtual, javax.swing.GroupLayout.PREFERRED_SIZE, 93, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addGap(6, 6, 6)
                        .addComponent(txt_AvancarLista, javax.swing.GroupLayout.PREFERRED_SIZE, 107, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addGap(6, 6, 6)
                        .addComponent(txt_VoltarLista, javax.swing.GroupLayout.PREFERRED_SIZE, 107, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                        .addContainerGap()
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                                .addComponent(btn_ContaProxima)
                                .addGap(19, 19, 19))
                            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                                .addComponent(btn_ContaAnterior)
                                .addGap(17, 17, 17)))))
                .addContainerGap(13, Short.MAX_VALUE))
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGap(6, 6, 6)
                .addComponent(txt_ContaAtual, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(6, 6, 6)
                .addComponent(box_ContaAtual, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(txt_AvancarLista, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btn_ContaProxima)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(txt_VoltarLista, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btn_ContaAnterior)
                .addContainerGap(20, Short.MAX_VALUE))
        );

        btn_Filtrar.setBackground(java.awt.Color.orange);
        btn_Filtrar.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btn_Filtrar.setText("FILTRAR");
        btn_Filtrar.addActionListener(this::btn_FiltrarActionPerformed);

        jLabel4.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel4.setText("Ordenação de Contas");

        jLabel5.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel5.setText("Filtragem de Contas");

        box_Ordem.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        box_Ordem.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Por saldo (decrescente)", "Por nome do titular (alfabética)" }));
        box_Ordem.setSelectedIndex(-1);
        box_Ordem.addActionListener(this::box_OrdemActionPerformed);

        btn_Ordem.setBackground(java.awt.Color.orange);
        btn_Ordem.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btn_Ordem.setText("ORDENAR");
        btn_Ordem.addActionListener(this::btn_OrdemActionPerformed);

        javax.swing.GroupLayout Tela_ContasLayout = new javax.swing.GroupLayout(Tela_Contas.getContentPane());
        Tela_Contas.getContentPane().setLayout(Tela_ContasLayout);
        Tela_ContasLayout.setHorizontalGroup(
            Tela_ContasLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Tela_ContasLayout.createSequentialGroup()
                .addGap(10, 10, 10)
                .addGroup(Tela_ContasLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(Tela_ContasLayout.createSequentialGroup()
                        .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 375, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(Tela_ContasLayout.createSequentialGroup()
                        .addGroup(Tela_ContasLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabel5)
                            .addComponent(jLabel3, javax.swing.GroupLayout.PREFERRED_SIZE, 362, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel4, javax.swing.GroupLayout.PREFERRED_SIZE, 189, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(0, 0, Short.MAX_VALUE)))
                .addContainerGap())
            .addGroup(Tela_ContasLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(Tela_ContasLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(Tela_ContasLayout.createSequentialGroup()
                        .addComponent(box_Filtro, javax.swing.GroupLayout.PREFERRED_SIZE, 375, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(18, 18, 18)
                        .addComponent(btn_Filtrar, javax.swing.GroupLayout.PREFERRED_SIZE, 117, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(Tela_ContasLayout.createSequentialGroup()
                        .addComponent(box_Ordem, javax.swing.GroupLayout.PREFERRED_SIZE, 375, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(18, 18, 18)
                        .addComponent(btn_Ordem, javax.swing.GroupLayout.PREFERRED_SIZE, 117, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        Tela_ContasLayout.setVerticalGroup(
            Tela_ContasLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Tela_ContasLayout.createSequentialGroup()
                .addGap(15, 15, 15)
                .addComponent(jLabel3, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(Tela_ContasLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 275, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addComponent(jLabel4)
                .addGap(7, 7, 7)
                .addGroup(Tela_ContasLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(box_Ordem, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btn_Ordem, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addGap(18, 18, 18)
                .addComponent(jLabel5)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(Tela_ContasLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(box_Filtro)
                    .addComponent(btn_Filtrar, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setLocation(new java.awt.Point(0, 0));
        setMinimumSize(new java.awt.Dimension(1280, 790));
        setPreferredSize(new java.awt.Dimension(1280, 790));
        setResizable(false);
        getContentPane().setLayout(new javax.swing.BoxLayout(getContentPane(), javax.swing.BoxLayout.LINE_AXIS));

        Tela_Principal.setBackground(new java.awt.Color(42, 42, 72));
        Tela_Principal.setMinimumSize(new java.awt.Dimension(1264, 755));
        Tela_Principal.setPreferredSize(new java.awt.Dimension(1264, 755));

        PainelDivisor.setFont(new java.awt.Font("Segoe UI", 0, 19)); // NOI18N

        Painel_Sacar.setBackground(new java.awt.Color(255, 243, 214));
        Painel_Sacar.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 3, true));

        txt_ValorSaque.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        txt_ValorSaque.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        txt_ValorSaque.setText("Valor para Saque:");

        box_ValorSaque.setFont(new java.awt.Font("Segoe UI", 0, 18)); // NOI18N

        btn_Sacar.setBackground(new java.awt.Color(255, 255, 0));
        btn_Sacar.setFont(new java.awt.Font("Segoe UI", 1, 36)); // NOI18N
        btn_Sacar.setText("SACAR");
        btn_Sacar.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                SacarMouseEntered(evt);
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                SacarMouseExited(evt);
            }
        });
        btn_Sacar.addActionListener(this::btn_SacarActionPerformed);

        javax.swing.GroupLayout Painel_SacarLayout = new javax.swing.GroupLayout(Painel_Sacar);
        Painel_Sacar.setLayout(Painel_SacarLayout);
        Painel_SacarLayout.setHorizontalGroup(
            Painel_SacarLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Painel_SacarLayout.createSequentialGroup()
                .addGroup(Painel_SacarLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(Painel_SacarLayout.createSequentialGroup()
                        .addGap(29, 29, 29)
                        .addComponent(txt_ValorSaque, javax.swing.GroupLayout.PREFERRED_SIZE, 218, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(box_ValorSaque, javax.swing.GroupLayout.PREFERRED_SIZE, 149, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(Painel_SacarLayout.createSequentialGroup()
                        .addGap(428, 428, 428)
                        .addComponent(btn_Sacar, javax.swing.GroupLayout.PREFERRED_SIZE, 272, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(453, Short.MAX_VALUE))
        );
        Painel_SacarLayout.setVerticalGroup(
            Painel_SacarLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Painel_SacarLayout.createSequentialGroup()
                .addGap(30, 30, 30)
                .addGroup(Painel_SacarLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(txt_ValorSaque)
                    .addComponent(box_ValorSaque, javax.swing.GroupLayout.PREFERRED_SIZE, 46, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(38, 38, 38)
                .addComponent(btn_Sacar, javax.swing.GroupLayout.PREFERRED_SIZE, 104, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(115, Short.MAX_VALUE))
        );

        PainelDivisor.addTab("Sacar", new javax.swing.ImageIcon(getClass().getResource("/img/Saque_Icon.png")), Painel_Sacar); // NOI18N

        Painel_Depositar.setBackground(new java.awt.Color(232, 255, 234));
        Painel_Depositar.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 3, true));

        txt_ValorDeposito.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        txt_ValorDeposito.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        txt_ValorDeposito.setText("Valor para Depósito:");

        box_ValorDeposito.setFont(new java.awt.Font("Segoe UI", 0, 18)); // NOI18N

        btn_Depositar.setBackground(java.awt.Color.green);
        btn_Depositar.setFont(new java.awt.Font("Segoe UI", 1, 36)); // NOI18N
        btn_Depositar.setText("DEPOSITAR");
        btn_Depositar.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                btn_DepositarMouseEntered(evt);
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                btn_DepositarMouseExited(evt);
            }
        });
        btn_Depositar.addActionListener(this::btn_DepositarActionPerformed);

        javax.swing.GroupLayout Painel_DepositarLayout = new javax.swing.GroupLayout(Painel_Depositar);
        Painel_Depositar.setLayout(Painel_DepositarLayout);
        Painel_DepositarLayout.setHorizontalGroup(
            Painel_DepositarLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Painel_DepositarLayout.createSequentialGroup()
                .addGap(29, 29, 29)
                .addComponent(txt_ValorDeposito)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(box_ValorDeposito, javax.swing.GroupLayout.PREFERRED_SIZE, 149, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(727, Short.MAX_VALUE))
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, Painel_DepositarLayout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(btn_Depositar, javax.swing.GroupLayout.PREFERRED_SIZE, 272, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(428, 428, 428))
        );
        Painel_DepositarLayout.setVerticalGroup(
            Painel_DepositarLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Painel_DepositarLayout.createSequentialGroup()
                .addGap(30, 30, 30)
                .addGroup(Painel_DepositarLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(txt_ValorDeposito)
                    .addComponent(box_ValorDeposito, javax.swing.GroupLayout.PREFERRED_SIZE, 46, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(38, 38, 38)
                .addComponent(btn_Depositar, javax.swing.GroupLayout.PREFERRED_SIZE, 104, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(115, Short.MAX_VALUE))
        );

        PainelDivisor.addTab("Depositar", new javax.swing.ImageIcon(getClass().getResource("/img/Deposit_Icon.png")), Painel_Depositar); // NOI18N

        Painel_Transacao.setBackground(new java.awt.Color(211, 168, 204));
        Painel_Transacao.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 3, true));

        txt_ContaTransferir.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        txt_ContaTransferir.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        txt_ContaTransferir.setText("N° da Conta a Transferir:");

        box_ContaTransferir.setFont(new java.awt.Font("Segoe UI", 0, 18)); // NOI18N
        box_ContaTransferir.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 2, true));
        box_ContaTransferir.setInputVerifier(new service.ValidadorNumerico());

        box_ValorTransferirReceber.setFont(new java.awt.Font("Segoe UI", 0, 18)); // NOI18N

        box_ContaReceber.setFont(new java.awt.Font("Segoe UI", 0, 18)); // NOI18N
        box_ContaReceber.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 2, true));
        box_ContaReceber.setInputVerifier(new service.ValidadorNumerico());

        txt_ContaReceber.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        txt_ContaReceber.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        txt_ContaReceber.setText("N° da Conta a Receber:");

        btn_Transferir.setBackground(java.awt.Color.magenta);
        btn_Transferir.setFont(new java.awt.Font("Segoe UI", 1, 36)); // NOI18N
        btn_Transferir.setText("TRANSFERIR");
        btn_Transferir.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                btn_TransferirMouseEntered(evt);
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                btn_TransferirMouseExited(evt);
            }
        });
        btn_Transferir.addActionListener(this::btn_TransferirActionPerformed);

        jLabel7.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/Transfer_Icon.png"))); // NOI18N

        txt_ContaTarifa.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        txt_ContaTarifa.setText("Tarifa a ser aplicada:");

        box_ContaTarifa.setFont(new java.awt.Font("Segoe UI", 0, 18)); // NOI18N
        box_ContaTarifa.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "FIXA", "PERCENTUAL", "ISENTA" }));

        btn_RegistroTransferencia.setBackground(new java.awt.Color(51, 255, 204));
        btn_RegistroTransferencia.setFont(new java.awt.Font("Segoe UI", 0, 18)); // NOI18N
        btn_RegistroTransferencia.setText("<html>Histórico de <br>Transferências</html>");
        btn_RegistroTransferencia.addActionListener(this::btn_RegistroTransferenciaActionPerformed);

        javax.swing.GroupLayout Painel_TransacaoLayout = new javax.swing.GroupLayout(Painel_Transacao);
        Painel_Transacao.setLayout(Painel_TransacaoLayout);
        Painel_TransacaoLayout.setHorizontalGroup(
            Painel_TransacaoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Painel_TransacaoLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(Painel_TransacaoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(Painel_TransacaoLayout.createSequentialGroup()
                        .addGroup(Painel_TransacaoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(Painel_TransacaoLayout.createSequentialGroup()
                                .addComponent(box_ContaTransferir, javax.swing.GroupLayout.PREFERRED_SIZE, 291, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(37, 37, 37)
                                .addComponent(box_ValorTransferirReceber, javax.swing.GroupLayout.PREFERRED_SIZE, 96, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(Painel_TransacaoLayout.createSequentialGroup()
                                .addComponent(txt_ContaTransferir, javax.swing.GroupLayout.PREFERRED_SIZE, 291, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(48, 48, 48)
                                .addComponent(jLabel7)))
                        .addGap(38, 38, 38)
                        .addGroup(Painel_TransacaoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(box_ContaReceber, javax.swing.GroupLayout.PREFERRED_SIZE, 274, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(txt_ContaReceber, javax.swing.GroupLayout.PREFERRED_SIZE, 274, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 123, Short.MAX_VALUE)
                        .addComponent(btn_Transferir)
                        .addGap(29, 29, 29))
                    .addGroup(Painel_TransacaoLayout.createSequentialGroup()
                        .addGap(177, 177, 177)
                        .addComponent(txt_ContaTarifa, javax.swing.GroupLayout.PREFERRED_SIZE, 189, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(box_ContaTarifa, javax.swing.GroupLayout.PREFERRED_SIZE, 174, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(btn_RegistroTransferencia, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(92, 92, 92))))
        );
        Painel_TransacaoLayout.setVerticalGroup(
            Painel_TransacaoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, Painel_TransacaoLayout.createSequentialGroup()
                .addGap(32, 32, 32)
                .addGroup(Painel_TransacaoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(Painel_TransacaoLayout.createSequentialGroup()
                        .addGroup(Painel_TransacaoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(txt_ContaTransferir, javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(jLabel7, javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(txt_ContaReceber, javax.swing.GroupLayout.Alignment.TRAILING))
                        .addGap(18, 18, 18)
                        .addGroup(Painel_TransacaoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(box_ContaTransferir, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(box_ValorTransferirReceber, javax.swing.GroupLayout.PREFERRED_SIZE, 39, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(box_ContaReceber, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                    .addGroup(Painel_TransacaoLayout.createSequentialGroup()
                        .addGap(38, 38, 38)
                        .addComponent(btn_Transferir, javax.swing.GroupLayout.PREFERRED_SIZE, 84, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addGroup(Painel_TransacaoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(Painel_TransacaoLayout.createSequentialGroup()
                        .addGap(35, 35, 35)
                        .addGroup(Painel_TransacaoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(txt_ContaTarifa, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(box_ContaTarifa, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                    .addGroup(Painel_TransacaoLayout.createSequentialGroup()
                        .addGap(24, 24, 24)
                        .addComponent(btn_RegistroTransferencia, javax.swing.GroupLayout.PREFERRED_SIZE, 72, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(83, Short.MAX_VALUE))
        );

        PainelDivisor.addTab("Transferir", new javax.swing.ImageIcon(getClass().getResource("/img/Transfer_Icon.png")), Painel_Transacao); // NOI18N

        Painel_AddConta.setBackground(new java.awt.Color(204, 255, 255));
        Painel_AddConta.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 3, true));

        txt_CadastroTitular.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        txt_CadastroTitular.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        txt_CadastroTitular.setText("Titular:");

        box_CadastroTitular.setFont(new java.awt.Font("Segoe UI", 0, 18)); // NOI18N
        box_CadastroTitular.setToolTipText("");
        box_CadastroTitular.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 2, true));
        box_CadastroTitular.addActionListener(this::box_CadastroTitularActionPerformed);

        txt_CadastroNumero.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        txt_CadastroNumero.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        txt_CadastroNumero.setText("Numero:");

        box_CadastroNumero.setFont(new java.awt.Font("Segoe UI", 0, 18)); // NOI18N
        box_CadastroNumero.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 2, true));
        box_CadastroNumero.setInputVerifier(new service.ValidadorNumerico());

        txt_CadastroSaldo.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        txt_CadastroSaldo.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        txt_CadastroSaldo.setText("Saldo:");

        box_CadastroSaldo.setFont(new java.awt.Font("Segoe UI", 0, 18)); // NOI18N
        box_CadastroSaldo.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 2, true));
        box_CadastroSaldo.setInputVerifier(new service.ValidadorNumerico());

        jLabel1.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        jLabel1.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel1.setText("CADASTRO DE NOVA CONTA");

        btn_Cadastrar.setBackground(java.awt.Color.cyan);
        btn_Cadastrar.setFont(new java.awt.Font("Segoe UI", 1, 36)); // NOI18N
        btn_Cadastrar.setText("CADASTRAR");
        btn_Cadastrar.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                btn_CadastrarMouseEntered(evt);
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                btn_CadastrarMouseExited(evt);
            }
        });
        btn_Cadastrar.addActionListener(this::btn_CadastrarActionPerformed);

        javax.swing.GroupLayout Painel_AddContaLayout = new javax.swing.GroupLayout(Painel_AddConta);
        Painel_AddConta.setLayout(Painel_AddContaLayout);
        Painel_AddContaLayout.setHorizontalGroup(
            Painel_AddContaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Painel_AddContaLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(Painel_AddContaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(Painel_AddContaLayout.createSequentialGroup()
                        .addComponent(jLabel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addContainerGap())
                    .addGroup(Painel_AddContaLayout.createSequentialGroup()
                        .addGap(39, 39, 39)
                        .addGroup(Painel_AddContaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(Painel_AddContaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, Painel_AddContaLayout.createSequentialGroup()
                                    .addComponent(txt_CadastroNumero)
                                    .addGap(18, 18, 18))
                                .addGroup(Painel_AddContaLayout.createSequentialGroup()
                                    .addComponent(txt_CadastroTitular)
                                    .addGap(34, 34, 34)))
                            .addGroup(Painel_AddContaLayout.createSequentialGroup()
                                .addComponent(txt_CadastroSaldo)
                                .addGap(29, 29, 29)))
                        .addGroup(Painel_AddContaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(box_CadastroTitular)
                            .addComponent(box_CadastroNumero, javax.swing.GroupLayout.DEFAULT_SIZE, 371, Short.MAX_VALUE)
                            .addComponent(box_CadastroSaldo))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 278, Short.MAX_VALUE)
                        .addComponent(btn_Cadastrar, javax.swing.GroupLayout.PREFERRED_SIZE, 272, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(68, 68, 68))))
        );
        Painel_AddContaLayout.setVerticalGroup(
            Painel_AddContaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Painel_AddContaLayout.createSequentialGroup()
                .addGap(14, 14, 14)
                .addComponent(jLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, 44, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGroup(Painel_AddContaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(Painel_AddContaLayout.createSequentialGroup()
                        .addGap(36, 36, 36)
                        .addComponent(btn_Cadastrar, javax.swing.GroupLayout.PREFERRED_SIZE, 104, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(Painel_AddContaLayout.createSequentialGroup()
                        .addGap(18, 18, 18)
                        .addGroup(Painel_AddContaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(txt_CadastroTitular)
                            .addComponent(box_CadastroTitular, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(18, 18, 18)
                        .addGroup(Painel_AddContaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(txt_CadastroNumero)
                            .addComponent(box_CadastroNumero, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(18, 18, 18)
                        .addGroup(Painel_AddContaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(txt_CadastroSaldo)
                            .addComponent(box_CadastroSaldo, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))))
                .addContainerGap(116, Short.MAX_VALUE))
        );

        PainelDivisor.addTab("Adicionar Conta", new javax.swing.ImageIcon(getClass().getResource("/img/AddAccount_Icon.png")), Painel_AddConta); // NOI18N

        Painel_DelConta.setBackground(new java.awt.Color(252, 228, 228));
        Painel_DelConta.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 3, true));

        txt_DeletarNumero.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        txt_DeletarNumero.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        txt_DeletarNumero.setText("Nº da Conta a ser deletada:");

        box_DeletarNumero.setFont(new java.awt.Font("Segoe UI", 0, 18)); // NOI18N
        box_DeletarNumero.setHorizontalAlignment(javax.swing.JTextField.CENTER);
        box_DeletarNumero.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 2, true));
        box_DeletarNumero.setInputVerifier(new service.ValidadorNumerico());

        btn_Deletar.setBackground(java.awt.Color.pink);
        btn_Deletar.setFont(new java.awt.Font("Segoe UI", 1, 36)); // NOI18N
        btn_Deletar.setText("Deletar");
        btn_Deletar.setMaximumSize(new java.awt.Dimension(243, 55));
        btn_Deletar.setMinimumSize(new java.awt.Dimension(243, 55));
        btn_Deletar.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                btn_DeletarMouseEntered(evt);
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                btn_DeletarMouseExited(evt);
            }
        });
        btn_Deletar.addActionListener(this::btn_DeletarActionPerformed);

        javax.swing.GroupLayout Painel_DelContaLayout = new javax.swing.GroupLayout(Painel_DelConta);
        Painel_DelConta.setLayout(Painel_DelContaLayout);
        Painel_DelContaLayout.setHorizontalGroup(
            Painel_DelContaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Painel_DelContaLayout.createSequentialGroup()
                .addGap(35, 35, 35)
                .addComponent(txt_DeletarNumero, javax.swing.GroupLayout.PREFERRED_SIZE, 323, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(box_DeletarNumero, javax.swing.GroupLayout.PREFERRED_SIZE, 197, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, Painel_DelContaLayout.createSequentialGroup()
                .addContainerGap(450, Short.MAX_VALUE)
                .addComponent(btn_Deletar, javax.swing.GroupLayout.PREFERRED_SIZE, 279, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(424, 424, 424))
        );
        Painel_DelContaLayout.setVerticalGroup(
            Painel_DelContaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Painel_DelContaLayout.createSequentialGroup()
                .addGap(41, 41, 41)
                .addGroup(Painel_DelContaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(txt_DeletarNumero)
                    .addComponent(box_DeletarNumero, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(48, 48, 48)
                .addComponent(btn_Deletar, javax.swing.GroupLayout.PREFERRED_SIZE, 104, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(108, Short.MAX_VALUE))
        );

        PainelDivisor.addTab("Deletar Conta", new javax.swing.ImageIcon(getClass().getResource("/img/DelAccount_Icon.png")), Painel_DelConta); // NOI18N

        Painel_Cotacoes.setBackground(new java.awt.Color(235, 245, 255));
        Painel_Cotacoes.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 3, true));

        txt_TituloCotacoes.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        txt_TituloCotacoes.setText("COTAÇÃO DE MOEDAS (EM REAIS - BRL)");

        txt_StatusCotacao.setFont(new java.awt.Font("Segoe UI", 2, 14)); // NOI18N
        txt_StatusCotacao.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        txt_StatusCotacao.setText("Clique em Atualizar para consultar");

        tab_Cotacoes.setFont(new java.awt.Font("Segoe UI", 0, 16)); // NOI18N
        tab_Cotacoes.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Moeda", "Compra (R$)", "Venda (R$)", "Variação (%)", "Saldo da Conta Convertido"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class
            };
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tab_Cotacoes.setRowHeight(36);
        jScrollPane2.setViewportView(tab_Cotacoes);

        btn_AtualizarCotacao.setBackground(new java.awt.Color(102, 204, 255));
        btn_AtualizarCotacao.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        btn_AtualizarCotacao.setText("<html><center>ATUALIZAR<br>COTAÇÕES</center></html>");
        btn_AtualizarCotacao.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                btn_AtualizarCotacaoMouseEntered(evt);
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                btn_AtualizarCotacaoMouseExited(evt);
            }
        });
        btn_AtualizarCotacao.addActionListener(this::btn_AtualizarCotacaoActionPerformed);

        javax.swing.GroupLayout Painel_CotacoesLayout = new javax.swing.GroupLayout(Painel_Cotacoes);
        Painel_Cotacoes.setLayout(Painel_CotacoesLayout);
        Painel_CotacoesLayout.setHorizontalGroup(
            Painel_CotacoesLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Painel_CotacoesLayout.createSequentialGroup()
                .addGap(28, 28, 28)
                .addGroup(Painel_CotacoesLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(Painel_CotacoesLayout.createSequentialGroup()
                        .addComponent(txt_TituloCotacoes)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(txt_StatusCotacao, javax.swing.GroupLayout.PREFERRED_SIZE, 420, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(Painel_CotacoesLayout.createSequentialGroup()
                        .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 785, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 62, Short.MAX_VALUE)
                        .addComponent(btn_AtualizarCotacao, javax.swing.GroupLayout.PREFERRED_SIZE, 250, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addGap(28, 28, 28))
        );
        Painel_CotacoesLayout.setVerticalGroup(
            Painel_CotacoesLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Painel_CotacoesLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(Painel_CotacoesLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(txt_TituloCotacoes)
                    .addComponent(txt_StatusCotacao))
                .addGap(18, 18, 18)
                .addGroup(Painel_CotacoesLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(Painel_CotacoesLayout.createSequentialGroup()
                        .addGap(35, 35, 35)
                        .addComponent(btn_AtualizarCotacao, javax.swing.GroupLayout.PREFERRED_SIZE, 104, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(85, Short.MAX_VALUE))
        );

        PainelDivisor.addTab("Cotações", new javax.swing.ImageIcon(getClass().getResource("/img/cotacao_icon.png")), Painel_Cotacoes); // NOI18N

        PainelPrincipal.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 3, true));

        txt_titular.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        txt_titular.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        txt_titular.setText("Titular:");

        box_titular.setEditable(false);
        box_titular.setFont(new java.awt.Font("Segoe UI", 0, 18)); // NOI18N
        box_titular.setToolTipText("");
        box_titular.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 2, true));
        box_titular.setFocusable(false);
        box_titular.addActionListener(this::box_titularActionPerformed);

        txt_numero.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        txt_numero.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        txt_numero.setText("Numero:");

        box_numero.setEditable(false);
        box_numero.setFont(new java.awt.Font("Segoe UI", 0, 18)); // NOI18N
        box_numero.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 2, true));
        box_numero.setFocusable(false);

        txt_saldo.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        txt_saldo.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        txt_saldo.setText("Saldo:");

        box_saldo.setEditable(false);
        box_saldo.setFont(new java.awt.Font("Segoe UI", 0, 18)); // NOI18N
        box_saldo.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 2, true));
        box_saldo.setFocusable(false);

        jLabel2.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel2.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel2.setText("<html>TROCAR DE CONTA:<br>(E filtragens/<br>ordenações de contas)</html>");

        btn_Contas.setBackground(java.awt.Color.pink);
        btn_Contas.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/Bank_Icon.png"))); // NOI18N
        btn_Contas.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(211, 82, 82), 3, true));
        btn_Contas.setFocusable(false);
        btn_Contas.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                trocarMouseEntered(evt);
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                trocarMouseExited(evt);
            }
        });
        btn_Contas.addActionListener(this::btn_ContasActionPerformed);

        jLabel6.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel6.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel6.setText("<html>ATENDIMENTO:</html>");

        btn_Atendimento.setBackground(new java.awt.Color(255, 255, 0));
        btn_Atendimento.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/Atendimento.png"))); // NOI18N
        btn_Atendimento.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(89, 1, 142), 3, true));
        btn_Atendimento.setFocusable(false);
        btn_Atendimento.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                btn_AtendimentotrocarMouseEntered(evt);
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                btn_AtendimentotrocarMouseExited(evt);
            }
        });
        btn_Atendimento.addActionListener(this::btn_AtendimentoActionPerformed);

        btn_Servidor.setBackground(new java.awt.Color(51, 255, 0));
        btn_Servidor.setFont(new java.awt.Font("Segoe UI", 1, 15)); // NOI18N
        btn_Servidor.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/Database_Icon.png"))); // NOI18N
        btn_Servidor.setMargin(new java.awt.Insets(2, 2, 2, 2));
        btn_Servidor.addActionListener(this::btn_ServidorActionPerformed);

        jLabel8.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel8.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel8.setText("<html>SERVIDOR<br>CLIENTE:</html>");

        javax.swing.GroupLayout PainelPrincipalLayout = new javax.swing.GroupLayout(PainelPrincipal);
        PainelPrincipal.setLayout(PainelPrincipalLayout);
        PainelPrincipalLayout.setHorizontalGroup(
            PainelPrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(PainelPrincipalLayout.createSequentialGroup()
                .addGap(32, 32, 32)
                .addGroup(PainelPrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(PainelPrincipalLayout.createSequentialGroup()
                        .addGroup(PainelPrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(txt_titular)
                            .addComponent(txt_saldo))
                        .addGap(37, 37, 37)
                        .addGroup(PainelPrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(box_saldo, javax.swing.GroupLayout.PREFERRED_SIZE, 360, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(box_titular, javax.swing.GroupLayout.PREFERRED_SIZE, 360, javax.swing.GroupLayout.PREFERRED_SIZE)))
                    .addGroup(PainelPrincipalLayout.createSequentialGroup()
                        .addComponent(txt_numero)
                        .addGap(18, 18, 18)
                        .addComponent(box_numero, javax.swing.GroupLayout.PREFERRED_SIZE, 360, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addGroup(PainelPrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(PainelPrincipalLayout.createSequentialGroup()
                        .addGap(64, 64, 64)
                        .addComponent(btn_Contas))
                    .addGroup(PainelPrincipalLayout.createSequentialGroup()
                        .addGap(40, 40, 40)
                        .addComponent(jLabel2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addGap(32, 32, 32)
                .addGroup(PainelPrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(PainelPrincipalLayout.createSequentialGroup()
                        .addComponent(jLabel6, javax.swing.GroupLayout.PREFERRED_SIZE, 175, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(jLabel8, javax.swing.GroupLayout.PREFERRED_SIZE, 175, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                    .addGroup(PainelPrincipalLayout.createSequentialGroup()
                        .addComponent(btn_Atendimento, javax.swing.GroupLayout.PREFERRED_SIZE, 161, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(btn_Servidor, javax.swing.GroupLayout.PREFERRED_SIZE, 160, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(18, 18, 18))))
        );
        PainelPrincipalLayout.setVerticalGroup(
            PainelPrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(PainelPrincipalLayout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(PainelPrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(txt_saldo)
                    .addComponent(box_saldo, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(42, 42, 42))
            .addGroup(PainelPrincipalLayout.createSequentialGroup()
                .addGroup(PainelPrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(PainelPrincipalLayout.createSequentialGroup()
                        .addGap(33, 33, 33)
                        .addGroup(PainelPrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(txt_titular)
                            .addComponent(box_titular, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(15, 15, 15))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, PainelPrincipalLayout.createSequentialGroup()
                        .addContainerGap()
                        .addGroup(PainelPrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabel2, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, PainelPrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                .addComponent(jLabel6, javax.swing.GroupLayout.PREFERRED_SIZE, 61, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addComponent(jLabel8, javax.swing.GroupLayout.PREFERRED_SIZE, 61, javax.swing.GroupLayout.PREFERRED_SIZE)))))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(PainelPrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(btn_Contas, javax.swing.GroupLayout.PREFERRED_SIZE, 139, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(PainelPrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(txt_numero)
                        .addComponent(box_numero, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(btn_Atendimento, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(btn_Servidor, javax.swing.GroupLayout.PREFERRED_SIZE, 0, Short.MAX_VALUE))
                .addContainerGap(24, Short.MAX_VALUE))
        );

        javax.swing.GroupLayout Tela_PrincipalLayout = new javax.swing.GroupLayout(Tela_Principal);
        Tela_Principal.setLayout(Tela_PrincipalLayout);
        Tela_PrincipalLayout.setHorizontalGroup(
            Tela_PrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Tela_PrincipalLayout.createSequentialGroup()
                .addGap(65, 65, 65)
                .addGroup(Tela_PrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(PainelDivisor)
                    .addComponent(PainelPrincipal, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap(56, Short.MAX_VALUE))
        );
        Tela_PrincipalLayout.setVerticalGroup(
            Tela_PrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, Tela_PrincipalLayout.createSequentialGroup()
                .addGap(28, 28, 28)
                .addComponent(PainelPrincipal, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(PainelDivisor, javax.swing.GroupLayout.PREFERRED_SIZE, 415, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(67, Short.MAX_VALUE))
        );

        PainelDivisor.getAccessibleContext().setAccessibleName("Metodos");
        PainelDivisor.getAccessibleContext().setAccessibleDescription("");

        getContentPane().add(Tela_Principal);

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void box_titularActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_box_titularActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_box_titularActionPerformed

    private void btn_SacarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btn_SacarActionPerformed
        if (contaAtual == null) return;

        try {
            double valor = ((Number) box_ValorSaque.getValue()).doubleValue();
            
            // O saque é feito direto no banco, sobre o saldo ATUAL de lá (que pode ter
            // sido alterado pelo servidor), e não sobre o saldo antigo guardado na tela.
            contaAtual.setSaldo(contaDAO.sacar(contaAtual.getNumero(), valor));
            
            exibirConta(contaAtual);
            
            sincronizarListaComBanco();
            contaService.atualizarContas(listaContas, "src/resources/contasAtualizada.txt");
            
            JOptionPane.showMessageDialog(this, 
                String.format("Saque de R$ %.2f realizado com sucesso!", valor),
                "Saque Concluído", 
                JOptionPane.INFORMATION_MESSAGE);
            
            box_ValorSaque.setValue(0);

        } catch (SaldoInsuficienteException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Valor Inválido", JOptionPane.WARNING_MESSAGE);
        } catch (ContaNaoEncontradaException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Conta Inexistente", JOptionPane.WARNING_MESSAGE);
        } catch (IOException | SQLException ex) {
            JOptionPane.showMessageDialog(this, "Erro ao salvar arquivo ou BDD: " + ex.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
        }
        
    }//GEN-LAST:event_btn_SacarActionPerformed

    private void SacarMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_SacarMouseEntered
        btn_Sacar.setBackground(Color.red);
        btn_Sacar.setForeground(Color.white);
    }//GEN-LAST:event_SacarMouseEntered

    private void SacarMouseExited(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_SacarMouseExited
        btn_Sacar.setBackground(Color.YELLOW);
        btn_Sacar.setForeground(Color.black);
    }//GEN-LAST:event_SacarMouseExited

    private void btn_ContasActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btn_ContasActionPerformed
        try {
            carregarDados();
        } catch (SQLException ex) {
            return;
        }
        listarContas();
        Tela_Contas.pack(); 
        Tela_Contas.setModal(true); 
        Tela_Contas.setLocationRelativeTo(this); 
        Tela_Contas.setVisible(true);
    }//GEN-LAST:event_btn_ContasActionPerformed

    private void btn_DepositarMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_DepositarMouseEntered
        btn_Depositar.setBackground(Color.red);
        btn_Depositar.setForeground(Color.white);
    }//GEN-LAST:event_btn_DepositarMouseEntered

    private void btn_DepositarMouseExited(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_DepositarMouseExited
        btn_Depositar.setBackground(Color.green);
        btn_Depositar.setForeground(Color.black);
    }//GEN-LAST:event_btn_DepositarMouseExited

    private void btn_DepositarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btn_DepositarActionPerformed
        if (contaAtual == null) return;

        try {
            double valor = ((Number) box_ValorDeposito.getValue()).doubleValue();
            
            // O depósito é feito direto no banco, sobre o saldo ATUAL de lá (que pode ter
            // sido alterado pelo servidor), e não sobre o saldo antigo guardado na tela.
            contaAtual.setSaldo(contaDAO.depositar(contaAtual.getNumero(), valor));
            
            exibirConta(contaAtual);
            
            sincronizarListaComBanco();
            contaService.atualizarContas(listaContas, "src/resources/contasAtualizada.txt");
            
            JOptionPane.showMessageDialog(this, 
                String.format("Depósito de R$ %.2f realizado com sucesso!", valor),
                "Depósito Concluído", 
                JOptionPane.INFORMATION_MESSAGE);
            
            box_ValorDeposito.setValue(0);

        } catch (DepositoInvalidoException ex){
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Deposito Inválido", JOptionPane.WARNING_MESSAGE);
        } catch (ContaNaoEncontradaException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Conta Inexistente", JOptionPane.WARNING_MESSAGE);
        } catch (IOException | SQLException ex) {
            JOptionPane.showMessageDialog(this, "Erro ao salvar arquivo ou BDD: " + ex.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
        }
    }//GEN-LAST:event_btn_DepositarActionPerformed

    private void box_CadastroTitularActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_box_CadastroTitularActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_box_CadastroTitularActionPerformed

    private void btn_CadastrarMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_CadastrarMouseEntered
        btn_Cadastrar.setBackground(Color.red);
        btn_Cadastrar.setForeground(Color.white);
    }//GEN-LAST:event_btn_CadastrarMouseEntered

    private void btn_CadastrarMouseExited(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_CadastrarMouseExited
        btn_Cadastrar.setBackground(Color.cyan);
        btn_Cadastrar.setForeground(Color.black);
    }//GEN-LAST:event_btn_CadastrarMouseExited

    private void btn_CadastrarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btn_CadastrarActionPerformed
        try {
            int numero = Integer.parseInt(box_CadastroNumero.getText().trim());
            
            boolean contaExiste = false;
            if (listaContas != null) {
                for (ContaCorrente c : listaContas) {
                    if (c.getNumero() == numero) {
                        contaExiste = true;
                        break;
                    }
                }
            }
            
            if (contaExiste) {
                JOptionPane.showMessageDialog(this, 
                    "A conta de número " + numero + " já está cadastrada no sistema!", 
                    "Cadastro Inválido", 
                    JOptionPane.WARNING_MESSAGE);
                return; // Interrompe a execução para não cadastrar duplicado
            }
            
            String titular = box_CadastroTitular.getText();
            double saldo = Double.parseDouble(box_CadastroSaldo.getText().trim());
            
            ContaCorrente novaConta = new ContaCorrente(numero, titular, saldo);
            
            listaContas.add(novaConta);
            contaService.atualizarContas(listaContas, "src/resources/contas.txt");
            contaDAO.inserir(novaConta);
            
            JOptionPane.showMessageDialog(this, 
                String.format("Conta de Número: %d, cadastrada com sucesso!", numero),
                "Cadastro Realizado", 
                JOptionPane.INFORMATION_MESSAGE);
            
            box_CadastroNumero.setText("");
            box_CadastroTitular.setText("");
            box_CadastroSaldo.setText("");
        }
        catch (IOException | SQLException ex) {
            JOptionPane.showMessageDialog(this, "Erro ao salvar arquivo ou BDD: " + ex.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
        }
            
            
    }//GEN-LAST:event_btn_CadastrarActionPerformed

    private void trocarMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_trocarMouseEntered
        btn_Contas.setBackground(Color.red);
    }//GEN-LAST:event_trocarMouseEntered

    private void trocarMouseExited(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_trocarMouseExited
        btn_Contas.setBackground(Color.pink);
    }//GEN-LAST:event_trocarMouseExited

    private void btn_FiltrarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btn_FiltrarActionPerformed
        //String opcao = box_Filtro.getSelectedItem().toString();
        int opcao = box_Filtro.getSelectedIndex();
        filtrarContas(opcao);
    }//GEN-LAST:event_btn_FiltrarActionPerformed

    private void btn_ContaAnteriorActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btn_ContaAnteriorActionPerformed
        if (this.nConta > 0) {
            nConta -= 1;
            this.contaAtual = listaContas.get(nConta);
            atualizarContaAtualDoBanco();
        }
        else {
            JOptionPane.showMessageDialog(this, "Você já está na primeira conta cadastrada.",
                "Início da Lista", JOptionPane.INFORMATION_MESSAGE);
        }
    }//GEN-LAST:event_btn_ContaAnteriorActionPerformed

    private void btn_ContaProximaActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btn_ContaProximaActionPerformed
        if (this.nConta < this.listaContas.size() - 1) {
            nConta += 1;
            this.contaAtual = listaContas.get(nConta);
            atualizarContaAtualDoBanco();
        }
        else{
            JOptionPane.showMessageDialog(this, "Não foi possível avançar. Limite de contas atingido.",
                "Erro de Navegação", JOptionPane.WARNING_MESSAGE);
        }

    }//GEN-LAST:event_btn_ContaProximaActionPerformed

    private void box_FiltroActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_box_FiltroActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_box_FiltroActionPerformed

    private void box_OrdemActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_box_OrdemActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_box_OrdemActionPerformed

    private void btn_OrdemActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btn_OrdemActionPerformed
        int opcao = box_Ordem.getSelectedIndex();
        ordenarContas(opcao);
    }//GEN-LAST:event_btn_OrdemActionPerformed

    private void btn_AtendimentoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btn_AtendimentoActionPerformed
        Tela_Atendimentos ta = new Tela_Atendimentos();
        ta.setLocationRelativeTo(this);
        ta.setVisible(true);
    }//GEN-LAST:event_btn_AtendimentoActionPerformed

    private void btn_AtendimentotrocarMouseExited(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_AtendimentotrocarMouseExited
        btn_Atendimento.setBackground(Color.YELLOW);
    }//GEN-LAST:event_btn_AtendimentotrocarMouseExited

    private void btn_AtendimentotrocarMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_AtendimentotrocarMouseEntered
        btn_Atendimento.setBackground(Color.RED);
    }//GEN-LAST:event_btn_AtendimentotrocarMouseEntered

    private void btn_DeletarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btn_DeletarActionPerformed
        try {
            int numero = Integer.parseInt(box_DeletarNumero.getText().trim());
            
            ContaCorrente contaParaDeletar = null;
            for (ContaCorrente c : listaContas) {
                if (c.getNumero() == numero) {
                    contaParaDeletar = c;
                    break;
                }
            }
            
            if (contaParaDeletar != null) {
                contaDAO.deletar(numero); 
                listaContas.remove(contaParaDeletar);
                contaService.atualizarContas(listaContas, "src/resources/contas.txt");
                
                carregarDados();
              
                box_DeletarNumero.setText("");
                
                JOptionPane.showMessageDialog(this, 
                    "Conta " + numero + " deletada com sucesso!", 
                    "Exclusão Concluída", 
                    JOptionPane.INFORMATION_MESSAGE);
                    
            } else {
                JOptionPane.showMessageDialog(this, 
                    "A conta de número " + numero + " não foi encontrada no sistema.", 
                    "Aviso", 
                    JOptionPane.WARNING_MESSAGE);
            }
            
        } catch (IOException | SQLException ex) {
            JOptionPane.showMessageDialog(this, 
                "Erro ao salvar arquivo ou BDD: " + ex.getMessage(), 
                "Erro", 
                JOptionPane.ERROR_MESSAGE);
        }
    }//GEN-LAST:event_btn_DeletarActionPerformed

    private void btn_DeletarMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_DeletarMouseEntered
        btn_Deletar.setBackground(Color.red);
        btn_Deletar.setForeground(Color.white);
    }//GEN-LAST:event_btn_DeletarMouseEntered

    private void btn_DeletarMouseExited(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_DeletarMouseExited
        btn_Deletar.setBackground(Color.pink);
        btn_Deletar.setForeground(Color.black);
    }//GEN-LAST:event_btn_DeletarMouseExited

    private void btn_TransferirMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_TransferirMouseEntered
        btn_Transferir.setBackground(Color.red);
        btn_Transferir.setForeground(Color.white);
    }//GEN-LAST:event_btn_TransferirMouseEntered

    private void btn_TransferirMouseExited(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_TransferirMouseExited
        btn_Transferir.setBackground(Color.magenta);
        btn_Transferir.setForeground(Color.black);
    }//GEN-LAST:event_btn_TransferirMouseExited

    private void btn_TransferirActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btn_TransferirActionPerformed
        try {
            double valor = ((Number) box_ValorTransferirReceber.getValue()).doubleValue();
            int numeroOrigem = Integer.parseInt(box_ContaTransferir.getText().trim());
            int numeroDestino = Integer.parseInt(box_ContaReceber.getText().trim());
            String tarifaSelecionada = box_ContaTarifa.getSelectedItem().toString();
            TarifaStrategy tarifaEnum = TarifaStrategy.valueOf(tarifaSelecionada);
            
            if (numeroOrigem == numeroDestino) {
                JOptionPane.showMessageDialog(this, 
                    "As contas informadas são as mesmas, informe contas diferentes e válidas", 
                    "Erro", 
                    JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            // Tarifa, conferência de saldo, débito, crédito e histórico acontecem numa única
            // transação no banco. Se algo falhar, a exceção chega aqui e nada é alterado.
            double valorTarifa = contaDAO.transferir(numeroOrigem, numeroDestino, valor, tarifaEnum);
            
            carregarDados();
            contaService.atualizarContas(listaContas, "src/resources/contas.txt");
            contaService.atualizarContas(listaContas, "src/resources/contasAtualizada.txt");
            
            JOptionPane.showMessageDialog(this, 
                String.format("Transferência da conta %d para a conta %d no valor de R$ %.2f e com tarifa no valor de R$ %.2f realizada com sucesso!",
                        numeroOrigem, numeroDestino, valor, valorTarifa),
                "Transferência concluída",  
                JOptionPane.INFORMATION_MESSAGE);
        
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, 
                "Informe apenas números nas contas de origem e destino.", 
                "Erro", 
                JOptionPane.ERROR_MESSAGE);
        } catch (ContaNaoEncontradaException ex) {
            JOptionPane.showMessageDialog(this, 
                "Alguma das contas informadas é inexistente, digite números de cadastro válidos.\n" + ex.getMessage(), 
                "Erro", 
                JOptionPane.ERROR_MESSAGE);
        } catch (SaldoInsuficienteException ex) {
            JOptionPane.showMessageDialog(this, 
                "Saldo insuficiente para transferência: " + ex.getMessage(), 
                "Erro", 
                JOptionPane.ERROR_MESSAGE);
        } catch (DepositoInvalidoException ex) {
            JOptionPane.showMessageDialog(this, 
                ex.getMessage(), 
                "Valor Inválido", 
                JOptionPane.WARNING_MESSAGE);
        } catch (IOException | SQLException ex) {
            JOptionPane.showMessageDialog(this, 
                "Transferência NÃO realizada. Erro ao salvar arquivo ou BDD: " + ex.getMessage(), 
                "Erro", 
                JOptionPane.ERROR_MESSAGE);
        }
    }//GEN-LAST:event_btn_TransferirActionPerformed

    private void btn_RegistroTransferenciaActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btn_RegistroTransferenciaActionPerformed
        TabelaRegistroTransferencia tbt = new TabelaRegistroTransferencia(this, true);
        tbt.setLocationRelativeTo(this);
        tbt.setVisible(true);
    }//GEN-LAST:event_btn_RegistroTransferenciaActionPerformed

    private void btn_AtualizarCotacaoMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_AtualizarCotacaoMouseEntered
        btn_AtualizarCotacao.setBackground(Color.RED);
        btn_AtualizarCotacao.setForeground(Color.WHITE);
    }//GEN-LAST:event_btn_AtualizarCotacaoMouseEntered

    private void btn_AtualizarCotacaoMouseExited(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_AtualizarCotacaoMouseExited
        btn_AtualizarCotacao.setBackground(new Color(102, 204, 255));
        btn_AtualizarCotacao.setForeground(Color.BLACK);
    }//GEN-LAST:event_btn_AtualizarCotacaoMouseExited

    private void btn_AtualizarCotacaoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btn_AtualizarCotacaoActionPerformed
        atualizarCotacoesAsync(true);
    }//GEN-LAST:event_btn_AtualizarCotacaoActionPerformed

    private void btn_ServidorActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btn_ServidorActionPerformed
        Tela_Servidor ts = new Tela_Servidor();
        ts.setLocationRelativeTo(this);
        ts.setVisible(true);
    }//GEN-LAST:event_btn_ServidorActionPerformed

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html 
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            logger.log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(() -> {
            try {
                new Tela_Inicial().setVisible(true);
            } catch (SQLException ex) {
                System.getLogger(Tela_Inicial.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
            }
        });
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JTabbedPane PainelDivisor;
    private javax.swing.JPanel PainelPrincipal;
    private javax.swing.JPanel Painel_AddConta;
    private javax.swing.JPanel Painel_Cotacoes;
    private javax.swing.JPanel Painel_DelConta;
    private javax.swing.JPanel Painel_Depositar;
    private javax.swing.JPanel Painel_Sacar;
    private javax.swing.JPanel Painel_Transacao;
    private javax.swing.JDialog Tela_Contas;
    private javax.swing.JPanel Tela_Principal;
    private javax.swing.JTextField box_CadastroNumero;
    private javax.swing.JTextField box_CadastroSaldo;
    private javax.swing.JTextField box_CadastroTitular;
    private javax.swing.JTextField box_ContaAtual;
    private javax.swing.JTextField box_ContaReceber;
    private javax.swing.JComboBox<String> box_ContaTarifa;
    private javax.swing.JTextField box_ContaTransferir;
    private javax.swing.JTextField box_DeletarNumero;
    private javax.swing.JComboBox<String> box_Filtro;
    private javax.swing.JComboBox<String> box_Ordem;
    private javax.swing.JSpinner box_ValorDeposito;
    private javax.swing.JSpinner box_ValorSaque;
    private javax.swing.JSpinner box_ValorTransferirReceber;
    private javax.swing.JTextField box_numero;
    private javax.swing.JTextField box_saldo;
    private javax.swing.JTextField box_titular;
    private javax.swing.JButton btn_Atendimento;
    private javax.swing.JButton btn_AtualizarCotacao;
    private javax.swing.JButton btn_Cadastrar;
    private javax.swing.JButton btn_ContaAnterior;
    private javax.swing.JButton btn_ContaProxima;
    private javax.swing.JButton btn_Contas;
    private javax.swing.JButton btn_Deletar;
    private javax.swing.JButton btn_Depositar;
    private javax.swing.JButton btn_Filtrar;
    private javax.swing.JButton btn_Ordem;
    private javax.swing.JButton btn_RegistroTransferencia;
    private javax.swing.JButton btn_Sacar;
    private javax.swing.JButton btn_Servidor;
    private javax.swing.JButton btn_Transferir;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JTable tab_Contas;
    private javax.swing.JTable tab_Cotacoes;
    private javax.swing.JLabel txt_AvancarLista;
    private javax.swing.JLabel txt_CadastroNumero;
    private javax.swing.JLabel txt_CadastroSaldo;
    private javax.swing.JLabel txt_CadastroTitular;
    private javax.swing.JLabel txt_ContaAtual;
    private javax.swing.JLabel txt_ContaReceber;
    private javax.swing.JLabel txt_ContaTarifa;
    private javax.swing.JLabel txt_ContaTransferir;
    private javax.swing.JLabel txt_DeletarNumero;
    private javax.swing.JLabel txt_StatusCotacao;
    private javax.swing.JLabel txt_TituloCotacoes;
    private javax.swing.JLabel txt_ValorDeposito;
    private javax.swing.JLabel txt_ValorSaque;
    private javax.swing.JLabel txt_VoltarLista;
    private javax.swing.JLabel txt_numero;
    private javax.swing.JLabel txt_saldo;
    private javax.swing.JLabel txt_titular;
    // End of variables declaration//GEN-END:variables
}