package view;

import dao.ContaDAO;
import java.awt.Color;
import java.awt.Component;
import java.time.LocalTime;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import model.ContaCorrente;
import tarefa.Atendimento;
import tarefa.StatusAtendimento;
import tarefa.TipoAtendimento;

/**
 *
 * @author cg3038751
 */

public class Tela_Atendimentos extends javax.swing.JFrame {

    private static final int COL_THREAD = 0;
    private static final int COL_CONTA = 1;
    private static final int COL_OPERACAO = 2;
    private static final int COL_VALOR = 3;
    private static final int COL_STATUS = 4;
    private static final int COL_ORDEM_INICIO = 5;
    private static final int COL_ORDEM_TERMINO = 6;
    private static final int COL_RESULTADO = 7;

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

    private final ContaDAO contaDAO = new ContaDAO();
    private final List<Atendimento> fila = new ArrayList<>();

    private int contadorInicio;
    private int contadorTermino;

    // Saldo de cada conta antes de iniciar, para conferir o resultado depois (Aula 09).
    private final Map<Integer, Double> saldosIniciais = new LinkedHashMap<>();

    public Tela_Atendimentos() {
        initComponents();
        configurarComponentes();
        carregarContas();
    }

    private void configurarComponentes() {
        box_Operacao.setModel(new DefaultComboBoxModel<>(TipoAtendimento.values()));

        tab_Atendimentos.getColumnModel().getColumn(COL_THREAD).setPreferredWidth(110);
        tab_Atendimentos.getColumnModel().getColumn(COL_CONTA).setPreferredWidth(60);
        tab_Atendimentos.getColumnModel().getColumn(COL_OPERACAO).setPreferredWidth(170);
        tab_Atendimentos.getColumnModel().getColumn(COL_VALOR).setPreferredWidth(90);
        tab_Atendimentos.getColumnModel().getColumn(COL_STATUS).setPreferredWidth(110);
        tab_Atendimentos.getColumnModel().getColumn(COL_ORDEM_INICIO).setPreferredWidth(100);
        tab_Atendimentos.getColumnModel().getColumn(COL_ORDEM_TERMINO).setPreferredWidth(110);
        tab_Atendimentos.getColumnModel().getColumn(COL_RESULTADO).setPreferredWidth(340);

        tab_Atendimentos.getColumnModel().getColumn(COL_STATUS).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object valor,
                    boolean selecionada, boolean foco, int linha, int coluna) {
                Component c = super.getTableCellRendererComponent(t, valor, selecionada, foco, linha, coluna);
                if (!selecionada) {
                    String s = String.valueOf(valor);
                    c.setForeground(Color.BLACK);
                    if (s.equals(StatusAtendimento.EM_ANDAMENTO.getRotulo())) {
                        c.setBackground(new Color(255, 243, 176));
                    } else if (s.equals(StatusAtendimento.CONCLUIDO.getRotulo())) {
                        c.setBackground(new Color(198, 239, 206));
                    } else if (s.equals(StatusAtendimento.ERRO.getRotulo())) {
                        c.setBackground(new Color(255, 199, 206));
                    } else {
                        c.setBackground(Color.WHITE);
                    }
                }
                return c;
            }
        });

        atualizarCampoValor();
    }

    private void carregarContas() {
        try {
            box_Conta.removeAllItems();
            for (ContaCorrente c : contaDAO.listar()) {
                box_Conta.addItem(new ItemConta(c.getNumero(), c.getTitular()));
            }
            log("Contas carregadas do banco de dados: " + box_Conta.getItemCount());
        } catch (Exception | Error e) {
            Throwable causa = (e.getCause() != null) ? e.getCause() : e;
            log("Não foi possível carregar as contas: " + causa.getMessage());
            txt_Status.setText("Sem conexão com o banco de dados.");
            txt_Status.setForeground(new Color(255, 120, 120));
            btn_Adicionar.setEnabled(false);
            btn_Iniciar.setEnabled(false);
        }
    }

    private boolean precisaValor(TipoAtendimento op) {
        return op == TipoAtendimento.DEPOSITO || op == TipoAtendimento.SAQUE;
    }

    private void atualizarCampoValor() {
        TipoAtendimento op = (TipoAtendimento) box_Operacao.getSelectedItem();
        box_Valor.setEnabled(op != null && precisaValor(op));
    }

    private void adicionarNaFila(int numeroConta, TipoAtendimento op, double valor, long tempoMs) {
        fila.add(new Atendimento(numeroConta, op, valor, tempoMs));
        DefaultTableModel modelo = (DefaultTableModel) tab_Atendimentos.getModel();
        modelo.addRow(new Object[]{
            "Atendimento-" + fila.size(),
            numeroConta,
            op.getDescricao(),
            precisaValor(op) ? String.format("R$ %.2f", valor) : "-",
            StatusAtendimento.AGUARDANDO.getRotulo(),
            "-",
            "-",
            ""
        });
    }

    private void atualizarLinha(Atendimento atendimento, StatusAtendimento status,
            String nomeThread, String mensagem) {
        int linha = fila.indexOf(atendimento);
        if (linha < 0) {
            return;
        }

        DefaultTableModel modelo = (DefaultTableModel) tab_Atendimentos.getModel();
        modelo.setValueAt(status.getRotulo(), linha, COL_STATUS);

        if (status == StatusAtendimento.EM_ANDAMENTO) {
            contadorInicio++;
            modelo.setValueAt(contadorInicio + "º", linha, COL_ORDEM_INICIO);
        } else if (status == StatusAtendimento.CONCLUIDO || status == StatusAtendimento.ERRO) {
            contadorTermino++;
            modelo.setValueAt(contadorTermino + "º", linha, COL_ORDEM_TERMINO);
            modelo.setValueAt(mensagem, linha, COL_RESULTADO);
        }

        log(nomeThread + " -> " + mensagem);
    }

    private void setControlesAtivos(boolean ativos) {
        btn_Adicionar.setEnabled(ativos);
        btn_Iniciar.setEnabled(ativos);
        btn_Limpar.setEnabled(ativos);
        chk_Sincronizar.setEnabled(ativos);
        box_Conta.setEnabled(ativos);
        box_Operacao.setEnabled(ativos);
        box_Tempo.setEnabled(ativos);
        if (ativos) {
            atualizarCampoValor();
        } else {
            box_Valor.setEnabled(false);
        }
    }

    private void log(String texto) {
        area_Log.append("[" + LocalTime.now().format(HORA) + "] " + texto + "\n");
        area_Log.setCaretPosition(area_Log.getDocument().getLength());
    }

    /** Guarda o saldo de cada conta ANTES de iniciar, para conferir o resultado depois. */
    private void registrarSaldosIniciais() {
        saldosIniciais.clear();
        for (Atendimento a : fila) {
            int numero = a.getNumeroConta();
            if (saldosIniciais.containsKey(numero)) {
                continue;
            }
            try {
                ContaCorrente c = contaDAO.buscarPorNumero(numero);
                if (c != null) {
                    saldosIniciais.put(numero, c.getSaldo());
                }
            } catch (SQLException e) {
                log("Não foi possível ler o saldo inicial da conta " + numero + ": " + e.getMessage());
            }
        }
    }

    /**
     * Compara, para cada conta movimentada, o saldo gravado no banco com o saldo
     * que as operações CONCLUÍDAS deveriam ter produzido. Se não baterem, houve
     * condição de corrida. Roda na thread coordenadora (não na thread do Swing).
     */
    private List<String> verificarConsistencia() {
        List<String> relatorio = new ArrayList<>();
        for (Map.Entry<Integer, Double> entrada : saldosIniciais.entrySet()) {
            int numero = entrada.getKey();
            double inicial = entrada.getValue();
            double esperado = inicial;
            boolean movimentada = false;

            for (Atendimento a : fila) {
                if (a.getNumeroConta() != numero) {
                    continue;
                }
                boolean deposito = a.getOperacao() == TipoAtendimento.DEPOSITO;
                boolean saque = a.getOperacao() == TipoAtendimento.SAQUE;
                if (deposito || saque) {
                    movimentada = true;
                }
                if (a.getStatusFinal() == StatusAtendimento.CONCLUIDO) {
                    if (deposito) {
                        esperado += a.getValor();
                    } else if (saque) {
                        esperado -= a.getValor();
                    }
                }
            }
            if (!movimentada) {
                continue;
            }

            try {
                ContaCorrente c = contaDAO.buscarPorNumero(numero);
                if (c == null) {
                    continue;
                }
                double finalBanco = c.getSaldo();
                String dados = String.format("conta %d | saldo inicial R$ %.2f | saldo gravado no banco R$ %.2f"
                        + " | saldo esperado pelas operações concluídas R$ %.2f", numero, inicial, finalBanco, esperado);
                if (Math.abs(finalBanco - esperado) < 0.005) {
                    relatorio.add("CONSISTENTE: " + dados);
                } else {
                    relatorio.add("INCONSISTÊNCIA: " + dados
                            + " -> as threads sobrescreveram o saldo uma da outra (condição de corrida).");
                }
            } catch (SQLException e) {
                relatorio.add("Não foi possível verificar a conta " + numero + ": " + e.getMessage());
            }
        }
        return relatorio;
    }

    private static class ItemConta {
        final int numero;
        final String titular;

        ItemConta(int numero, String titular) {
            this.numero = numero;
            this.titular = titular;
        }

        @Override
        public String toString() {
            return numero + " - " + titular;
        }
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        Tela_Principal = new javax.swing.JPanel();
        txt_Titulo = new javax.swing.JLabel();
        Painel_Novo = new javax.swing.JPanel();
        txt_Conta = new javax.swing.JLabel();
        box_Conta = new javax.swing.JComboBox<>();
        txt_Operacao = new javax.swing.JLabel();
        box_Operacao = new javax.swing.JComboBox<>();
        txt_Valor = new javax.swing.JLabel();
        box_Valor = new javax.swing.JSpinner();
        txt_Tempo = new javax.swing.JLabel();
        box_Tempo = new javax.swing.JSpinner();
        txt_Dica = new javax.swing.JLabel();
        btn_Adicionar = new javax.swing.JButton();
        Painel_Fila = new javax.swing.JPanel();
        txt_Fila = new javax.swing.JLabel();
        chk_Sincronizar = new javax.swing.JCheckBox();
        jScrollPane1 = new javax.swing.JScrollPane();
        tab_Atendimentos = new javax.swing.JTable();
        Painel_Log = new javax.swing.JPanel();
        txt_Log = new javax.swing.JLabel();
        jScrollPane2 = new javax.swing.JScrollPane();
        area_Log = new javax.swing.JTextArea();
        btn_Iniciar = new javax.swing.JButton();
        btn_Limpar = new javax.swing.JButton();
        txt_Status = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Atendimentos Bancários Concorrentes");
        setMinimumSize(new java.awt.Dimension(1180, 775));
        setResizable(false);
        getContentPane().setLayout(new javax.swing.BoxLayout(getContentPane(), javax.swing.BoxLayout.LINE_AXIS));

        Tela_Principal.setBackground(new java.awt.Color(42, 42, 72));
        Tela_Principal.setMinimumSize(new java.awt.Dimension(1180, 775));
        Tela_Principal.setPreferredSize(new java.awt.Dimension(1180, 775));

        txt_Titulo.setFont(new java.awt.Font("Segoe UI", 1, 32)); // NOI18N
        txt_Titulo.setForeground(new java.awt.Color(255, 255, 255));
        txt_Titulo.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        txt_Titulo.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/Bank_Icon.png"))); // NOI18N
        txt_Titulo.setText("ATENDIMENTOS BANCÁRIOS CONCORRENTES");

        Painel_Novo.setBackground(new java.awt.Color(230, 230, 252));
        Painel_Novo.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 3, true));

        txt_Conta.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        txt_Conta.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        txt_Conta.setText("Conta:");

        box_Conta.setFont(new java.awt.Font("Segoe UI", 0, 18)); // NOI18N

        txt_Operacao.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        txt_Operacao.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        txt_Operacao.setText("Operação:");

        box_Operacao.setFont(new java.awt.Font("Segoe UI", 0, 18)); // NOI18N
        box_Operacao.addActionListener(this::box_OperacaoActionPerformed);

        txt_Valor.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        txt_Valor.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        txt_Valor.setText("Valor (R$):");

        box_Valor.setFont(new java.awt.Font("Segoe UI", 0, 18)); // NOI18N
        box_Valor.setModel(new javax.swing.SpinnerNumberModel(0.0d, 0.0d, 1000000.0d, 10.0d));

        txt_Tempo.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        txt_Tempo.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        txt_Tempo.setText("Tempo (ms):");

        box_Tempo.setFont(new java.awt.Font("Segoe UI", 0, 18)); // NOI18N
        box_Tempo.setModel(new javax.swing.SpinnerNumberModel(1500, 500, 10000, 500));

        txt_Dica.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txt_Dica.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        txt_Dica.setText("<html>Dica: marque ou desmarque o synchronized<br>e compare o saldo final das contas.</html>");

        btn_Adicionar.setBackground(java.awt.Color.cyan);
        btn_Adicionar.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        btn_Adicionar.setText("ADICIONAR");
        btn_Adicionar.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                btn_AdicionarMouseEntered(evt);
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                btn_AdicionarMouseExited(evt);
            }
        });
        btn_Adicionar.addActionListener(this::btn_AdicionarActionPerformed);

        javax.swing.GroupLayout Painel_NovoLayout = new javax.swing.GroupLayout(Painel_Novo);
        Painel_Novo.setLayout(Painel_NovoLayout);
        Painel_NovoLayout.setHorizontalGroup(
            Painel_NovoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Painel_NovoLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(Painel_NovoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(Painel_NovoLayout.createSequentialGroup()
                        .addComponent(txt_Conta, javax.swing.GroupLayout.PREFERRED_SIZE, 75, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(box_Conta, javax.swing.GroupLayout.PREFERRED_SIZE, 290, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(18, 18, 18)
                        .addComponent(txt_Operacao, javax.swing.GroupLayout.PREFERRED_SIZE, 115, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(box_Operacao, javax.swing.GroupLayout.PREFERRED_SIZE, 320, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(Painel_NovoLayout.createSequentialGroup()
                        .addComponent(txt_Valor, javax.swing.GroupLayout.PREFERRED_SIZE, 120, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(box_Valor, javax.swing.GroupLayout.PREFERRED_SIZE, 130, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(24, 24, 24)
                        .addComponent(txt_Tempo, javax.swing.GroupLayout.PREFERRED_SIZE, 130, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(box_Tempo, javax.swing.GroupLayout.PREFERRED_SIZE, 130, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(18, 18, 18)
                        .addComponent(txt_Dica, javax.swing.GroupLayout.PREFERRED_SIZE, 270, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 24, Short.MAX_VALUE)
                .addComponent(btn_Adicionar, javax.swing.GroupLayout.PREFERRED_SIZE, 220, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(16, 16, 16))
        );
        Painel_NovoLayout.setVerticalGroup(
            Painel_NovoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Painel_NovoLayout.createSequentialGroup()
                .addGap(14, 14, 14)
                .addGroup(Painel_NovoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(Painel_NovoLayout.createSequentialGroup()
                        .addGroup(Painel_NovoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(txt_Conta, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(box_Conta, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(txt_Operacao, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(box_Operacao, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(18, 18, 18)
                        .addGroup(Painel_NovoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(Painel_NovoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                .addComponent(txt_Valor, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addComponent(box_Valor, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addComponent(txt_Tempo, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addComponent(box_Tempo, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addComponent(txt_Dica, javax.swing.GroupLayout.PREFERRED_SIZE, 52, javax.swing.GroupLayout.PREFERRED_SIZE)))
                    .addComponent(btn_Adicionar, javax.swing.GroupLayout.PREFERRED_SIZE, 50, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(14, Short.MAX_VALUE))
        );

        Painel_Fila.setBackground(new java.awt.Color(255, 243, 214));
        Painel_Fila.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 3, true));

        txt_Fila.setFont(new java.awt.Font("Segoe UI", 1, 21)); // NOI18N
        txt_Fila.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        txt_Fila.setText("Fila de Atendimentos:");

        chk_Sincronizar.setBackground(new java.awt.Color(255, 243, 214));
        chk_Sincronizar.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        chk_Sincronizar.setSelected(true);
        chk_Sincronizar.setText("Proteger com synchronized");
        chk_Sincronizar.setFocusable(false);

        tab_Atendimentos.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tab_Atendimentos.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Thread", "Conta", "Operação", "Valor", "Status", "Ordem de início", "Ordem de término", "Resultado"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.String.class, java.lang.Integer.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class
            };
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false, false
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tab_Atendimentos.setRowHeight(24);
        jScrollPane1.setViewportView(tab_Atendimentos);

        javax.swing.GroupLayout Painel_FilaLayout = new javax.swing.GroupLayout(Painel_Fila);
        Painel_Fila.setLayout(Painel_FilaLayout);
        Painel_FilaLayout.setHorizontalGroup(
            Painel_FilaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Painel_FilaLayout.createSequentialGroup()
                .addGap(15, 15, 15)
                .addGroup(Painel_FilaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(Painel_FilaLayout.createSequentialGroup()
                        .addComponent(txt_Fila, javax.swing.GroupLayout.PREFERRED_SIZE, 420, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(chk_Sincronizar))
                    .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 1085, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(14, Short.MAX_VALUE))
        );
        Painel_FilaLayout.setVerticalGroup(
            Painel_FilaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Painel_FilaLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(Painel_FilaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(txt_Fila, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(chk_Sincronizar))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 138, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(12, Short.MAX_VALUE))
        );

        Painel_Log.setBackground(new java.awt.Color(232, 255, 234));
        Painel_Log.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 3, true));

        txt_Log.setFont(new java.awt.Font("Segoe UI", 1, 21)); // NOI18N
        txt_Log.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        txt_Log.setText("Registro de Eventos:");

        area_Log.setEditable(false);
        area_Log.setColumns(20);
        area_Log.setFont(new java.awt.Font("Monospaced", 0, 12)); // NOI18N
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
                    .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 1085, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(14, Short.MAX_VALUE))
        );
        Painel_LogLayout.setVerticalGroup(
            Painel_LogLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Painel_LogLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(txt_Log, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 82, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(10, Short.MAX_VALUE))
        );

        btn_Iniciar.setBackground(java.awt.Color.green);
        btn_Iniciar.setFont(new java.awt.Font("Segoe UI", 1, 36)); // NOI18N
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

        btn_Limpar.setBackground(java.awt.Color.orange);
        btn_Limpar.setFont(new java.awt.Font("Segoe UI", 1, 36)); // NOI18N
        btn_Limpar.setText("LIMPAR");
        btn_Limpar.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                btn_LimparMouseEntered(evt);
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                btn_LimparMouseExited(evt);
            }
        });
        btn_Limpar.addActionListener(this::btn_LimparActionPerformed);

        txt_Status.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        txt_Status.setForeground(new java.awt.Color(255, 255, 255));
        txt_Status.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        txt_Status.setText("Adicione atendimentos à fila.");

        javax.swing.GroupLayout Tela_PrincipalLayout = new javax.swing.GroupLayout(Tela_Principal);
        Tela_Principal.setLayout(Tela_PrincipalLayout);
        Tela_PrincipalLayout.setHorizontalGroup(
            Tela_PrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Tela_PrincipalLayout.createSequentialGroup()
                .addGap(30, 30, 30)
                .addGroup(Tela_PrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(txt_Titulo, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(Painel_Novo, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(Painel_Fila, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(Painel_Log, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(Tela_PrincipalLayout.createSequentialGroup()
                        .addComponent(btn_Iniciar, javax.swing.GroupLayout.PREFERRED_SIZE, 330, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(20, 20, 20)
                        .addComponent(btn_Limpar, javax.swing.GroupLayout.PREFERRED_SIZE, 250, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(20, 20, 20)
                        .addComponent(txt_Status, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
                .addContainerGap(30, Short.MAX_VALUE))
        );
        Tela_PrincipalLayout.setVerticalGroup(
            Tela_PrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Tela_PrincipalLayout.createSequentialGroup()
                .addGap(10, 10, 10)
                .addComponent(txt_Titulo)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(Painel_Novo, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(Painel_Fila, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(Painel_Log, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(Tela_PrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(btn_Iniciar, javax.swing.GroupLayout.DEFAULT_SIZE, 64, Short.MAX_VALUE)
                    .addComponent(btn_Limpar, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(txt_Status, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap(30, Short.MAX_VALUE))
        );

        getContentPane().add(Tela_Principal);

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void box_OperacaoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_box_OperacaoActionPerformed
        atualizarCampoValor();
    }//GEN-LAST:event_box_OperacaoActionPerformed

    private void btn_AdicionarMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_AdicionarMouseEntered
        btn_Adicionar.setBackground(Color.RED);
        btn_Adicionar.setForeground(Color.WHITE);
    }//GEN-LAST:event_btn_AdicionarMouseEntered

    private void btn_AdicionarMouseExited(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_AdicionarMouseExited
        btn_Adicionar.setBackground(Color.CYAN);
        btn_Adicionar.setForeground(Color.BLACK);
    }//GEN-LAST:event_btn_AdicionarMouseExited

    private void btn_AdicionarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btn_AdicionarActionPerformed
        ItemConta conta = (ItemConta) box_Conta.getSelectedItem();
        TipoAtendimento op = (TipoAtendimento) box_Operacao.getSelectedItem();
        if (conta == null || op == null) {
            JOptionPane.showMessageDialog(this, "Nenhuma conta disponível.",
                    "Atenção", JOptionPane.WARNING_MESSAGE);
            return;
        }

        double valor = 0.0;
        if (precisaValor(op)) {
            valor = ((Number) box_Valor.getValue()).doubleValue();
        }

        long tempo = ((Number) box_Tempo.getValue()).longValue();
        adicionarNaFila(conta.numero, op, valor, tempo);
    }//GEN-LAST:event_btn_AdicionarActionPerformed

    private void btn_IniciarMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_IniciarMouseEntered
        btn_Iniciar.setBackground(Color.RED);
        btn_Iniciar.setForeground(Color.WHITE);
    }//GEN-LAST:event_btn_IniciarMouseEntered

    private void btn_IniciarMouseExited(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_IniciarMouseExited
        btn_Iniciar.setBackground(Color.GREEN);
        btn_Iniciar.setForeground(Color.BLACK);
    }//GEN-LAST:event_btn_IniciarMouseExited

    private void btn_IniciarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btn_IniciarActionPerformed
        if (fila.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Adicione ao menos um atendimento à fila.",
                    "Fila vazia", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        registrarSaldosIniciais();
        final boolean sincronizar = chk_Sincronizar.isSelected();

        setControlesAtivos(false);
        contadorInicio = 0;
        contadorTermino = 0;
        txt_Status.setForeground(Color.YELLOW);
        txt_Status.setText("Atendimentos em andamento...");

        DefaultTableModel modelo = (DefaultTableModel) tab_Atendimentos.getModel();
        for (int i = 0; i < fila.size(); i++) {
            modelo.setValueAt(StatusAtendimento.AGUARDANDO.getRotulo(), i, COL_STATUS);
            modelo.setValueAt("-", i, COL_ORDEM_INICIO);
            modelo.setValueAt("-", i, COL_ORDEM_TERMINO);
            modelo.setValueAt("", i, COL_RESULTADO);
        }
        log("---- Iniciando " + fila.size() + " atendimentos | "
                + (sincronizar ? "COM synchronized" : "SEM synchronized") + " ----");

        final List<Thread> threads = new ArrayList<>();
        for (int i = 0; i < fila.size(); i++) {
            Atendimento atendimento = fila.get(i);
            atendimento.setSincronizado(sincronizar);

            atendimento.setListener((a, status, mensagem) -> {
                final String nomeThread = Thread.currentThread().getName();
                SwingUtilities.invokeLater(() -> atualizarLinha(a, status, nomeThread, mensagem));
            });

            threads.add(new Thread(atendimento, "Atendimento-" + (i + 1)));
        }

        for (Thread t : threads) {
            t.start();
        }

        Thread coordenador = new Thread(() -> {
            try {
                for (Thread t : threads) {
                    t.join();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            // Conferência feita aqui (fora da thread do Swing) e exibida em seguida.
            final List<String> relatorio = verificarConsistencia();
            final boolean inconsistente = relatorio.stream().anyMatch(l -> l.startsWith("INCONSISTÊNCIA"));

            SwingUtilities.invokeLater(() -> {
                log("Todos os atendimentos foram concluídos.");
                for (String linha : relatorio) {
                    log(linha);
                }
                if (inconsistente) {
                    txt_Status.setText("<html>Concluído, mas o saldo ficou INCONSISTENTE (veja o registro).</html>");
                    txt_Status.setForeground(new Color(255, 120, 120));
                } else {
                    txt_Status.setText("Todos os atendimentos foram concluídos. Saldo consistente.");
                    txt_Status.setForeground(Color.GREEN);
                }
                setControlesAtivos(true);
            });
        }, "Coordenador");
        coordenador.start();
    }//GEN-LAST:event_btn_IniciarActionPerformed

    private void btn_LimparMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_LimparMouseEntered
        btn_Limpar.setBackground(Color.RED);
        btn_Limpar.setForeground(Color.WHITE);
    }//GEN-LAST:event_btn_LimparMouseEntered

    private void btn_LimparMouseExited(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_LimparMouseExited
        btn_Limpar.setBackground(Color.ORANGE);
        btn_Limpar.setForeground(Color.BLACK);
    }//GEN-LAST:event_btn_LimparMouseExited

    private void btn_LimparActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btn_LimparActionPerformed
        fila.clear();
        saldosIniciais.clear();
        DefaultTableModel modelo = (DefaultTableModel) tab_Atendimentos.getModel();
        modelo.setRowCount(0);
        txt_Status.setForeground(Color.WHITE);
        txt_Status.setText("Adicione atendimentos à fila.");
    }//GEN-LAST:event_btn_LimparActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPanel Painel_Fila;
    private javax.swing.JPanel Painel_Log;
    private javax.swing.JPanel Painel_Novo;
    private javax.swing.JPanel Tela_Principal;
    private javax.swing.JTextArea area_Log;
    private javax.swing.JComboBox<ItemConta> box_Conta;
    private javax.swing.JComboBox<tarefa.TipoAtendimento> box_Operacao;
    private javax.swing.JSpinner box_Tempo;
    private javax.swing.JSpinner box_Valor;
    private javax.swing.JButton btn_Adicionar;
    private javax.swing.JButton btn_Iniciar;
    private javax.swing.JButton btn_Limpar;
    private javax.swing.JCheckBox chk_Sincronizar;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JTable tab_Atendimentos;
    private javax.swing.JLabel txt_Conta;
    private javax.swing.JLabel txt_Dica;
    private javax.swing.JLabel txt_Fila;
    private javax.swing.JLabel txt_Log;
    private javax.swing.JLabel txt_Operacao;
    private javax.swing.JLabel txt_Status;
    private javax.swing.JLabel txt_Tempo;
    private javax.swing.JLabel txt_Titulo;
    private javax.swing.JLabel txt_Valor;
    // End of variables declaration//GEN-END:variables
}