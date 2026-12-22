package view;

import java.awt.Color;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.JButton;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import rede.OuvinteServidor;
import rede.ServidorBanco;

/**
 *
 * @author cg3038751
 */

public class Tela_Servidor extends javax.swing.JFrame {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

    private final ServidorBanco servidor;
    private DefaultTableModel modelo;

    /**
     * Creates new form Tela_Servidor
     */
    public Tela_Servidor() {
        servidor = new ServidorBanco(new OuvinteServidor() {
            @Override
            public void aoRegistrar(String mensagem) {
                SwingUtilities.invokeLater(() -> log(mensagem));
            }

            @Override
            public void aoMudarEstado() {
                SwingUtilities.invokeLater(() -> atualizarTela());
            }
        });

        initComponents();
        // Porta sem separador de milhar (fora do código gerado pelo Form Editor).
        box_Porta.setEditor(new javax.swing.JSpinner.NumberEditor(box_Porta, "#"));
        modelo = (DefaultTableModel) tab_Contas.getModel();
        atualizarTela();

        // As contas também são alteradas FORA do servidor (Tela Inicial, transferências,
        // atendimentos). Por isso a tabela é reconsultada ao banco a cada 2 segundos.
        // O Timer do Swing executa na thread da interface, então é seguro mexer na tela.
        new javax.swing.Timer(2000, e -> atualizarTabelaContas()).start();
    }

    /** Relê as contas do banco sem mexer no status/botões; só atualiza a tabela se mudou. */
    private void atualizarTabelaContas() {
        try {
            java.util.List<Object[]> contas = servidor.getGerenciador().resumoContas();
            boolean igual = contas.size() == modelo.getRowCount();
            for (int i = 0; igual && i < contas.size(); i++) {
                Object[] c = contas.get(i);
                String saldo = String.format(Locale.US, "R$ %.2f", (Double) c[2]);
                igual = c[0].equals(modelo.getValueAt(i, 0))
                        && c[1].equals(modelo.getValueAt(i, 1))
                        && saldo.equals(modelo.getValueAt(i, 2));
            }
            if (!igual) {
                modelo.setRowCount(0);
                for (Object[] c : contas) {
                    modelo.addRow(new Object[]{c[0], c[1], String.format(Locale.US, "R$ %.2f", (Double) c[2])});
                }
            }
        } catch (SQLException | RuntimeException | LinkageError e) {
            // Falha momentânea de banco: mantém a tabela atual e tenta de novo no próximo ciclo.
        }
    }

    /** Atualiza tabela de contas, contador de clientes e estado dos botões. */
    private void atualizarTela() {
        modelo.setRowCount(0);
        String erroBanco = null;
        try {
            for (Object[] c : servidor.getGerenciador().resumoContas()) {
                modelo.addRow(new Object[]{c[0], c[1], String.format(Locale.US, "R$ %.2f", (Double) c[2])});
            }
        } catch (SQLException | RuntimeException | LinkageError e) {
            erroBanco = "Não foi possível ler as contas do banco: " + e.getMessage();
        }
        txt_Clientes.setText("Clientes conectados: " + servidor.getClientesConectados());

        boolean rodando = servidor.isRodando();
        box_Porta.setEnabled(!rodando);
        btn_Iniciar.setEnabled(!rodando);
        btn_Parar.setEnabled(rodando);
        restaurarCores();

        if (erroBanco != null) {
            exibirStatus(erroBanco, new Color(255, 150, 150));
        } else if (rodando) {
            exibirStatus("Servidor em execução. Aguardando clientes...", new Color(150, 255, 170));
        } else {
            exibirStatus("Servidor parado.", Color.WHITE);
        }
    }

    private void exibirStatus(String texto, Color cor) {
        txt_Status.setForeground(cor);
        txt_Status.setText(texto);
    }

    private void log(String texto) {
        area_Log.append("[" + LocalTime.now().format(HORA) + "] " + texto + "\n");
        area_Log.setCaretPosition(area_Log.getDocument().getLength());
    }

    private void hoverEntrou(JButton botao) {
        if (botao.isEnabled()) {
            botao.setBackground(Color.red);
            botao.setForeground(Color.white);
        }
    }

    private void hoverSaiu(JButton botao, Color corOriginal) {
        botao.setBackground(corOriginal);
        botao.setForeground(Color.black);
    }

    private void restaurarCores() {
        hoverSaiu(btn_Iniciar, Color.green);
        hoverSaiu(btn_Parar, Color.pink);
    }

    /** Ao fechar a janela, o servidor é parado e a porta é liberada. */
    @Override
    public void dispose() {
        servidor.parar();
        super.dispose();
    }

    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(() -> {
            Tela_Servidor tela = new Tela_Servidor();
            tela.setVisible(true);
        });
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        Tela_Principal = new javax.swing.JPanel();
        txt_Titulo = new javax.swing.JLabel();
        Painel_Config = new javax.swing.JPanel();
        txt_Porta = new javax.swing.JLabel();
        box_Porta = new javax.swing.JSpinner();
        txt_Clientes = new javax.swing.JLabel();
        btn_Iniciar = new javax.swing.JButton();
        btn_Parar = new javax.swing.JButton();
        Painel_Contas = new javax.swing.JPanel();
        txt_Contas = new javax.swing.JLabel();
        jScrollPane1 = new javax.swing.JScrollPane();
        tab_Contas = new javax.swing.JTable();
        Painel_Log = new javax.swing.JPanel();
        txt_Log = new javax.swing.JLabel();
        jScrollPane2 = new javax.swing.JScrollPane();
        area_Log = new javax.swing.JTextArea();
        txt_Status = new javax.swing.JLabel();
        btn_Cliente = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Servidor do Banco");
        setMinimumSize(new java.awt.Dimension(1180, 775));
        setResizable(false);
        getContentPane().setLayout(new javax.swing.BoxLayout(getContentPane(), javax.swing.BoxLayout.LINE_AXIS));

        Tela_Principal.setBackground(new java.awt.Color(42, 42, 72));
        Tela_Principal.setMinimumSize(new java.awt.Dimension(1180, 775));
        Tela_Principal.setPreferredSize(new java.awt.Dimension(1180, 775));

        txt_Titulo.setFont(new java.awt.Font("Segoe UI", 1, 32)); // NOI18N
        txt_Titulo.setForeground(new java.awt.Color(255, 255, 255));
        txt_Titulo.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        txt_Titulo.setText("SERVIDOR DO BANCO");

        Painel_Config.setBackground(new java.awt.Color(230, 230, 252));
        Painel_Config.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 3, true));

        txt_Porta.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        txt_Porta.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        txt_Porta.setText("Porta:");

        box_Porta.setFont(new java.awt.Font("Segoe UI", 0, 18)); // NOI18N
        box_Porta.setModel(new javax.swing.SpinnerNumberModel(5000, 1024, 65535, 1));

        txt_Clientes.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        txt_Clientes.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        txt_Clientes.setText("Clientes conectados: 0");

        btn_Iniciar.setBackground(java.awt.Color.green);
        btn_Iniciar.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        btn_Iniciar.setText("INICIAR");
        btn_Iniciar.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                btn_IniciarMouseEntered(evt);
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                btn_IniciarMouseExited(evt);
            }
        });
        btn_Iniciar.addActionListener(this::btn_IniciarActionPerformed);

        btn_Parar.setBackground(java.awt.Color.pink);
        btn_Parar.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        btn_Parar.setText("PARAR");
        btn_Parar.setEnabled(false);
        btn_Parar.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                btn_PararMouseEntered(evt);
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                btn_PararMouseExited(evt);
            }
        });
        btn_Parar.addActionListener(this::btn_PararActionPerformed);

        javax.swing.GroupLayout Painel_ConfigLayout = new javax.swing.GroupLayout(Painel_Config);
        Painel_Config.setLayout(Painel_ConfigLayout);
        Painel_ConfigLayout.setHorizontalGroup(
            Painel_ConfigLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Painel_ConfigLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addComponent(txt_Porta, javax.swing.GroupLayout.PREFERRED_SIZE, 80, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(box_Porta, javax.swing.GroupLayout.PREFERRED_SIZE, 130, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(35, 35, 35)
                .addComponent(txt_Clientes, javax.swing.GroupLayout.PREFERRED_SIZE, 340, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(btn_Iniciar, javax.swing.GroupLayout.PREFERRED_SIZE, 220, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(20, 20, 20)
                .addComponent(btn_Parar, javax.swing.GroupLayout.PREFERRED_SIZE, 220, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(20, 20, 20))
        );
        Painel_ConfigLayout.setVerticalGroup(
            Painel_ConfigLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Painel_ConfigLayout.createSequentialGroup()
                .addGap(15, 15, 15)
                .addGroup(Painel_ConfigLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(txt_Porta, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(box_Porta, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(txt_Clientes, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btn_Iniciar, javax.swing.GroupLayout.PREFERRED_SIZE, 60, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btn_Parar, javax.swing.GroupLayout.PREFERRED_SIZE, 60, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(14, Short.MAX_VALUE))
        );

        Painel_Contas.setBackground(new java.awt.Color(255, 243, 214));
        Painel_Contas.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 3, true));

        txt_Contas.setFont(new java.awt.Font("Segoe UI", 1, 21)); // NOI18N
        txt_Contas.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        txt_Contas.setText("Contas em Memória:");

        tab_Contas.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tab_Contas.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Nº Conta", "Titular", "Saldo"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.Integer.class, java.lang.String.class, java.lang.String.class
            };
            boolean[] canEdit = new boolean [] {
                false, false, false
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tab_Contas.setRowHeight(24);
        jScrollPane1.setViewportView(tab_Contas);

        javax.swing.GroupLayout Painel_ContasLayout = new javax.swing.GroupLayout(Painel_Contas);
        Painel_Contas.setLayout(Painel_ContasLayout);
        Painel_ContasLayout.setHorizontalGroup(
            Painel_ContasLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Painel_ContasLayout.createSequentialGroup()
                .addGap(15, 15, 15)
                .addGroup(Painel_ContasLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(txt_Contas, javax.swing.GroupLayout.PREFERRED_SIZE, 420, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 505, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(14, Short.MAX_VALUE))
        );
        Painel_ContasLayout.setVerticalGroup(
            Painel_ContasLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Painel_ContasLayout.createSequentialGroup()
                .addGap(8, 8, 8)
                .addComponent(txt_Contas, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 418, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(12, Short.MAX_VALUE))
        );

        Painel_Log.setBackground(new java.awt.Color(232, 255, 234));
        Painel_Log.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 3, true));

        txt_Log.setFont(new java.awt.Font("Segoe UI", 1, 21)); // NOI18N
        txt_Log.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        txt_Log.setText("Registro de Eventos:");

        area_Log.setEditable(false);
        area_Log.setColumns(20);
        area_Log.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        area_Log.setRows(5);
        jScrollPane2.setViewportView(area_Log);

        javax.swing.GroupLayout Painel_LogLayout = new javax.swing.GroupLayout(Painel_Log);
        Painel_Log.setLayout(Painel_LogLayout);
        Painel_LogLayout.setHorizontalGroup(
            Painel_LogLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Painel_LogLayout.createSequentialGroup()
                .addGap(15, 15, 15)
                .addGroup(Painel_LogLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(txt_Log, javax.swing.GroupLayout.PREFERRED_SIZE, 420, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 533, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(14, Short.MAX_VALUE))
        );
        Painel_LogLayout.setVerticalGroup(
            Painel_LogLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Painel_LogLayout.createSequentialGroup()
                .addGap(8, 8, 8)
                .addComponent(txt_Log, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 418, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(12, Short.MAX_VALUE))
        );

        txt_Status.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        txt_Status.setForeground(new java.awt.Color(255, 255, 255));
        txt_Status.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        txt_Status.setText("Servidor parado.");

        btn_Cliente.setBackground(java.awt.Color.pink);
        btn_Cliente.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        btn_Cliente.setText("ADICIONAR CLIENTE");
        btn_Cliente.setMargin(new java.awt.Insets(2, 2, 2, 2));
        btn_Cliente.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                btn_ClienteMouseEntered(evt);
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                btn_ClienteMouseExited(evt);
            }
        });
        btn_Cliente.addActionListener(this::btn_ClienteActionPerformed);

        javax.swing.GroupLayout Tela_PrincipalLayout = new javax.swing.GroupLayout(Tela_Principal);
        Tela_Principal.setLayout(Tela_PrincipalLayout);
        Tela_PrincipalLayout.setHorizontalGroup(
            Tela_PrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Tela_PrincipalLayout.createSequentialGroup()
                .addGap(30, 30, 30)
                .addGroup(Tela_PrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(Painel_Config, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(Tela_PrincipalLayout.createSequentialGroup()
                        .addComponent(Painel_Contas, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(12, 12, 12)
                        .addComponent(Painel_Log, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                    .addComponent(txt_Status, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(Tela_PrincipalLayout.createSequentialGroup()
                        .addComponent(txt_Titulo, javax.swing.GroupLayout.PREFERRED_SIZE, 344, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(btn_Cliente, javax.swing.GroupLayout.PREFERRED_SIZE, 490, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(30, Short.MAX_VALUE))
        );
        Tela_PrincipalLayout.setVerticalGroup(
            Tela_PrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Tela_PrincipalLayout.createSequentialGroup()
                .addGroup(Tela_PrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(Tela_PrincipalLayout.createSequentialGroup()
                        .addGap(10, 10, 10)
                        .addComponent(txt_Titulo, javax.swing.GroupLayout.PREFERRED_SIZE, 70, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(10, 10, 10))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, Tela_PrincipalLayout.createSequentialGroup()
                        .addContainerGap()
                        .addComponent(btn_Cliente, javax.swing.GroupLayout.PREFERRED_SIZE, 50, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(18, 18, 18)))
                .addComponent(Painel_Config, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(15, 15, 15)
                .addGroup(Tela_PrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(Painel_Contas, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(Painel_Log, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addGap(15, 15, 15)
                .addComponent(txt_Status, javax.swing.GroupLayout.PREFERRED_SIZE, 45, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(30, Short.MAX_VALUE))
        );

        getContentPane().add(Tela_Principal);

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void btn_IniciarMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_IniciarMouseEntered
        hoverEntrou(btn_Iniciar);
    }//GEN-LAST:event_btn_IniciarMouseEntered

    private void btn_IniciarMouseExited(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_IniciarMouseExited
        hoverSaiu(btn_Iniciar, Color.green);
    }//GEN-LAST:event_btn_IniciarMouseExited

    private void btn_IniciarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btn_IniciarActionPerformed
        int porta = ((Number) box_Porta.getValue()).intValue();
        try {
            servidor.iniciar(porta);
        } catch (IOException e) {
            log("Não foi possível iniciar na porta " + porta + ": " + e.getMessage());
            exibirStatus("Porta " + porta + " indisponível (já está em uso?).", new Color(255, 150, 150));
        }
    }//GEN-LAST:event_btn_IniciarActionPerformed

    private void btn_PararMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_PararMouseEntered
        hoverEntrou(btn_Parar);
    }//GEN-LAST:event_btn_PararMouseEntered

    private void btn_PararMouseExited(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_PararMouseExited
        hoverSaiu(btn_Parar, Color.pink);
    }//GEN-LAST:event_btn_PararMouseExited

    private void btn_PararActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btn_PararActionPerformed
        servidor.parar();
    }//GEN-LAST:event_btn_PararActionPerformed

    private void btn_ClienteMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_ClienteMouseEntered
        btn_Cliente.setBackground(Color.RED);
        btn_Cliente.setForeground(Color.WHITE);
    }//GEN-LAST:event_btn_ClienteMouseEntered

    private void btn_ClienteMouseExited(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_ClienteMouseExited
        btn_Cliente.setBackground(Color.PINK);
        btn_Cliente.setForeground(Color.BLACK);
    }//GEN-LAST:event_btn_ClienteMouseExited

    private void btn_ClienteActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btn_ClienteActionPerformed
        // Abre a tela do cliente em uma nova janela.
        Tela_Cliente tc = new Tela_Cliente();
        tc.setLocationRelativeTo(this);
        tc.setVisible(true);
    }//GEN-LAST:event_btn_ClienteActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPanel Painel_Config;
    private javax.swing.JPanel Painel_Contas;
    private javax.swing.JPanel Painel_Log;
    private javax.swing.JPanel Tela_Principal;
    private javax.swing.JTextArea area_Log;
    private javax.swing.JSpinner box_Porta;
    private javax.swing.JButton btn_Cliente;
    private javax.swing.JButton btn_Iniciar;
    private javax.swing.JButton btn_Parar;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JTable tab_Contas;
    private javax.swing.JLabel txt_Clientes;
    private javax.swing.JLabel txt_Contas;
    private javax.swing.JLabel txt_Log;
    private javax.swing.JLabel txt_Porta;
    private javax.swing.JLabel txt_Status;
    private javax.swing.JLabel txt_Titulo;
    // End of variables declaration//GEN-END:variables
}