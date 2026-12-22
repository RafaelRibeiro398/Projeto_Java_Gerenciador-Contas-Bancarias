package view;

import java.awt.Color;
import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.JButton;
import javax.swing.SwingUtilities;
import rede.ClienteBanco;

/**
 *
 * @author cg3038751
 */

public class Tela_Cliente extends javax.swing.JFrame {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");
    private static final Color VERDE = new Color(30, 120, 50);
    private static final Color VERMELHO = new Color(180, 30, 30);
    private static final Color CINZA = new Color(60, 60, 60);

    private final ClienteBanco cliente = new ClienteBanco();

    /**
     * Creates new form Tela_Cliente
     */
    public Tela_Cliente() {
        initComponents();
        // Formatação dos campos numéricos (fora do código gerado pelo Form Editor).
        box_Porta.setEditor(new javax.swing.JSpinner.NumberEditor(box_Porta, "#"));
        box_Valor.setEditor(new javax.swing.JSpinner.NumberEditor(box_Valor, "#,##0.00"));
        atualizarControles(false);
    }

    // ------------------------------------------------------------------
    // Estado da tela
    // ------------------------------------------------------------------

    private void atualizarControles(boolean conectado) {
        box_Endereco.setEnabled(!conectado);
        box_Porta.setEnabled(!conectado);
        btn_Conectar.setEnabled(!conectado);
        btn_Desconectar.setEnabled(conectado);
        box_Conta.setEnabled(conectado);
        box_Valor.setEnabled(conectado);
        btn_Consultar.setEnabled(conectado);
        btn_Depositar.setEnabled(conectado);
        btn_Sacar.setEnabled(conectado);
        restaurarCores();
    }

    /** Enquanto aguarda a rede, nada pode ser clicado. */
    private void bloquearControles() {
        box_Endereco.setEnabled(false);
        box_Porta.setEnabled(false);
        btn_Conectar.setEnabled(false);
        btn_Desconectar.setEnabled(false);
        box_Conta.setEnabled(false);
        box_Valor.setEnabled(false);
        btn_Consultar.setEnabled(false);
        btn_Depositar.setEnabled(false);
        btn_Sacar.setEnabled(false);
        restaurarCores();
    }

    private void exibirStatus(String texto, Color cor) {
        txt_Status.setForeground(cor);
        txt_Status.setText(texto);
    }

    private void mostrarResultado(String texto, Color cor) {
        txt_Resultado.setForeground(cor);
        txt_Resultado.setText(texto);
    }

    private void log(String texto) {
        area_Log.append("[" + LocalTime.now().format(HORA) + "] " + texto + "\n");
        area_Log.setCaretPosition(area_Log.getDocument().getLength());
    }

    // ------------------------------------------------------------------
    // Operações de rede (cada uma em sua própria thread)
    // ------------------------------------------------------------------

    private void conectar() {
        final String texto = box_Endereco.getText().trim();
        final String endereco = texto.isEmpty() ? "localhost" : texto;
        final int porta = ((Number) box_Porta.getValue()).intValue();

        bloquearControles();
        exibirStatus("Conectando a " + endereco + ":" + porta + "...", Color.WHITE);

        Thread conexao = new Thread(() -> {
            try {
                cliente.conectar(endereco, porta);
                SwingUtilities.invokeLater(() -> {
                    log("Conectado a " + endereco + ":" + porta);
                    exibirStatus("Conectado a " + endereco + ":" + porta, new Color(150, 255, 170));
                    mostrarResultado("Escolha uma operação.", CINZA);
                    atualizarControles(true);
                });
            } catch (IOException e) {
                SwingUtilities.invokeLater(() -> {
                    log("Falha na conexão: " + e.getMessage());
                    exibirStatus("Não foi possível conectar. O servidor está em execução?", new Color(255, 150, 150));
                    atualizarControles(false);
                });
            }
        }, "Conexao");
        conexao.start();
    }

    private void enviarSolicitacao(final String solicitacao) {
        bloquearControles();
        log("Solicitação enviada: " + solicitacao);

        Thread requisicao = new Thread(() -> {
            try {
                String resposta = cliente.enviar(solicitacao);
                SwingUtilities.invokeLater(() -> {
                    log("Resposta recebida: " + resposta);
                    mostrarResultado(ClienteBanco.traduzirResposta(resposta),
                            ClienteBanco.isErro(resposta) ? VERMELHO : VERDE);
                    atualizarControles(true);
                });
            } catch (IOException e) {
                SwingUtilities.invokeLater(() -> {
                    log("Conexão perdida: " + e.getMessage());
                    cliente.fechar();
                    mostrarResultado("Conexão com o servidor perdida.", VERMELHO);
                    exibirStatus("Desconectado.", new Color(255, 150, 150));
                    atualizarControles(false);
                });
            }
        }, "Requisicao");
        requisicao.start();
    }

    private void desconectar() {
        bloquearControles();

        Thread desconexao = new Thread(() -> {
            try {
                cliente.enviar("SAIR");
            } catch (IOException ignorada) {
                // O servidor pode ja ter encerrado a conexao.
            }
            cliente.fechar();
            SwingUtilities.invokeLater(() -> {
                log("Desconectado do servidor.");
                exibirStatus("Desconectado.", Color.WHITE);
                mostrarResultado("Conecte-se ao servidor para começar.", CINZA);
                atualizarControles(false);
            });
        }, "Desconexao");
        desconexao.start();
    }

    private String lerConta() {
        return box_Conta.getText().trim();
    }

    /** O protocolo usa ponto como separador decimal. */
    private String lerValor() {
        return String.format(Locale.US, "%.2f", ((Number) box_Valor.getValue()).doubleValue());
    }

    // ------------------------------------------------------------------
    // Cores dos botões (efeito de passar o mouse)
    // ------------------------------------------------------------------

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
        hoverSaiu(btn_Conectar, Color.cyan);
        hoverSaiu(btn_Desconectar, Color.pink);
        hoverSaiu(btn_Consultar, Color.cyan);
        hoverSaiu(btn_Depositar, Color.green);
        hoverSaiu(btn_Sacar, Color.yellow);
    }

    /** Ao fechar a janela, a conexão com o servidor é encerrada. */
    @Override
    public void dispose() {
        cliente.fechar();
        super.dispose();
    }

    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(() -> {
            Tela_Cliente tela = new Tela_Cliente();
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
        Painel_Conexao = new javax.swing.JPanel();
        txt_Endereco = new javax.swing.JLabel();
        box_Endereco = new javax.swing.JTextField();
        txt_Porta = new javax.swing.JLabel();
        box_Porta = new javax.swing.JSpinner();
        Painel_Operacao = new javax.swing.JPanel();
        txt_Conta = new javax.swing.JLabel();
        box_Conta = new javax.swing.JTextField();
        txt_Valor = new javax.swing.JLabel();
        box_Valor = new javax.swing.JSpinner();
        btn_Consultar = new javax.swing.JButton();
        btn_Depositar = new javax.swing.JButton();
        btn_Sacar = new javax.swing.JButton();
        txt_Resultado = new javax.swing.JLabel();
        Painel_Log = new javax.swing.JPanel();
        txt_Log = new javax.swing.JLabel();
        jScrollPane1 = new javax.swing.JScrollPane();
        area_Log = new javax.swing.JTextArea();
        txt_Status = new javax.swing.JLabel();
        btn_Desconectar = new javax.swing.JButton();
        btn_Conectar = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Cliente do Banco");
        setMinimumSize(new java.awt.Dimension(656, 690));
        setPreferredSize(new java.awt.Dimension(656, 690));
        getContentPane().setLayout(new javax.swing.BoxLayout(getContentPane(), javax.swing.BoxLayout.LINE_AXIS));

        Tela_Principal.setBackground(new java.awt.Color(42, 42, 72));
        Tela_Principal.setMinimumSize(new java.awt.Dimension(1180, 775));
        Tela_Principal.setPreferredSize(new java.awt.Dimension(1180, 775));

        txt_Titulo.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        txt_Titulo.setForeground(new java.awt.Color(255, 255, 255));
        txt_Titulo.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        txt_Titulo.setText("CLIENTE DO BANCO");

        Painel_Conexao.setBackground(new java.awt.Color(230, 230, 252));
        Painel_Conexao.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 3, true));

        txt_Endereco.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        txt_Endereco.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        txt_Endereco.setText("Servidor:");

        box_Endereco.setFont(new java.awt.Font("Segoe UI", 0, 18)); // NOI18N
        box_Endereco.setHorizontalAlignment(javax.swing.JTextField.CENTER);
        box_Endereco.setText("localhost");
        box_Endereco.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 2, true));

        txt_Porta.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        txt_Porta.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        txt_Porta.setText("Porta:");

        box_Porta.setFont(new java.awt.Font("Segoe UI", 0, 18)); // NOI18N
        box_Porta.setModel(new javax.swing.SpinnerNumberModel(5000, 1, 65535, 1));

        javax.swing.GroupLayout Painel_ConexaoLayout = new javax.swing.GroupLayout(Painel_Conexao);
        Painel_Conexao.setLayout(Painel_ConexaoLayout);
        Painel_ConexaoLayout.setHorizontalGroup(
            Painel_ConexaoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Painel_ConexaoLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addComponent(txt_Endereco)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(box_Endereco, javax.swing.GroupLayout.PREFERRED_SIZE, 214, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(txt_Porta, javax.swing.GroupLayout.PREFERRED_SIZE, 60, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(box_Porta, javax.swing.GroupLayout.PREFERRED_SIZE, 120, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        Painel_ConexaoLayout.setVerticalGroup(
            Painel_ConexaoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Painel_ConexaoLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(Painel_ConexaoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(txt_Endereco, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(box_Endereco, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(txt_Porta, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(box_Porta, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        Painel_Operacao.setBackground(new java.awt.Color(232, 255, 234));
        Painel_Operacao.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 3, true));

        txt_Conta.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        txt_Conta.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        txt_Conta.setText("Nº da Conta:");

        box_Conta.setFont(new java.awt.Font("Segoe UI", 0, 18)); // NOI18N
        box_Conta.setHorizontalAlignment(javax.swing.JTextField.CENTER);
        box_Conta.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 2, true));
        box_Conta.setEnabled(false);

        txt_Valor.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        txt_Valor.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        txt_Valor.setText("Valor (R$):");

        box_Valor.setFont(new java.awt.Font("Segoe UI", 0, 18)); // NOI18N
        box_Valor.setModel(new javax.swing.SpinnerNumberModel(0.0d, 0.0d, 1000000.0d, 10.0d));
        box_Valor.setEnabled(false);

        btn_Consultar.setBackground(java.awt.Color.cyan);
        btn_Consultar.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        btn_Consultar.setText("CONSULTAR");
        btn_Consultar.setEnabled(false);
        btn_Consultar.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                btn_ConsultarMouseEntered(evt);
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                btn_ConsultarMouseExited(evt);
            }
        });
        btn_Consultar.addActionListener(this::btn_ConsultarActionPerformed);

        btn_Depositar.setBackground(java.awt.Color.green);
        btn_Depositar.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        btn_Depositar.setText("DEPOSITAR");
        btn_Depositar.setEnabled(false);
        btn_Depositar.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                btn_DepositarMouseEntered(evt);
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                btn_DepositarMouseExited(evt);
            }
        });
        btn_Depositar.addActionListener(this::btn_DepositarActionPerformed);

        btn_Sacar.setBackground(new java.awt.Color(255, 255, 0));
        btn_Sacar.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        btn_Sacar.setText("SACAR");
        btn_Sacar.setEnabled(false);
        btn_Sacar.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                btn_SacarMouseEntered(evt);
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                btn_SacarMouseExited(evt);
            }
        });
        btn_Sacar.addActionListener(this::btn_SacarActionPerformed);

        txt_Resultado.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        txt_Resultado.setForeground(new java.awt.Color(60, 60, 60));
        txt_Resultado.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        txt_Resultado.setText("Conecte-se ao servidor para começar.");

        javax.swing.GroupLayout Painel_OperacaoLayout = new javax.swing.GroupLayout(Painel_Operacao);
        Painel_Operacao.setLayout(Painel_OperacaoLayout);
        Painel_OperacaoLayout.setHorizontalGroup(
            Painel_OperacaoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Painel_OperacaoLayout.createSequentialGroup()
                .addGroup(Painel_OperacaoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addGroup(Painel_OperacaoLayout.createSequentialGroup()
                        .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(btn_Consultar)
                        .addGap(33, 33, 33)
                        .addComponent(btn_Depositar)
                        .addGap(18, 18, 18)
                        .addComponent(btn_Sacar, javax.swing.GroupLayout.PREFERRED_SIZE, 152, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(Painel_OperacaoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(Painel_OperacaoLayout.createSequentialGroup()
                            .addGap(20, 20, 20)
                            .addComponent(txt_Conta)
                            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                            .addComponent(box_Conta, javax.swing.GroupLayout.PREFERRED_SIZE, 131, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                            .addComponent(txt_Valor, javax.swing.GroupLayout.PREFERRED_SIZE, 111, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                            .addComponent(box_Valor, javax.swing.GroupLayout.PREFERRED_SIZE, 112, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGroup(Painel_OperacaoLayout.createSequentialGroup()
                            .addGap(65, 65, 65)
                            .addComponent(txt_Resultado, javax.swing.GroupLayout.PREFERRED_SIZE, 401, javax.swing.GroupLayout.PREFERRED_SIZE))))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        Painel_OperacaoLayout.setVerticalGroup(
            Painel_OperacaoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Painel_OperacaoLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(Painel_OperacaoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(txt_Conta, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(box_Conta, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(txt_Valor, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(box_Valor, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(25, 25, 25)
                .addGroup(Painel_OperacaoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btn_Consultar, javax.swing.GroupLayout.PREFERRED_SIZE, 75, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btn_Depositar, javax.swing.GroupLayout.PREFERRED_SIZE, 75, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btn_Sacar, javax.swing.GroupLayout.PREFERRED_SIZE, 75, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(txt_Resultado, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
        );

        Painel_Log.setBackground(new java.awt.Color(255, 243, 214));
        Painel_Log.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 3, true));

        txt_Log.setFont(new java.awt.Font("Segoe UI", 1, 21)); // NOI18N
        txt_Log.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        txt_Log.setText("Solicitações e Respostas:");

        area_Log.setEditable(false);
        area_Log.setColumns(20);
        area_Log.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        area_Log.setRows(5);
        jScrollPane1.setViewportView(area_Log);

        javax.swing.GroupLayout Painel_LogLayout = new javax.swing.GroupLayout(Painel_Log);
        Painel_Log.setLayout(Painel_LogLayout);
        Painel_LogLayout.setHorizontalGroup(
            Painel_LogLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Painel_LogLayout.createSequentialGroup()
                .addGap(15, 15, 15)
                .addGroup(Painel_LogLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(txt_Log, javax.swing.GroupLayout.PREFERRED_SIZE, 420, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 507, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(18, Short.MAX_VALUE))
        );
        Painel_LogLayout.setVerticalGroup(
            Painel_LogLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Painel_LogLayout.createSequentialGroup()
                .addGap(8, 8, 8)
                .addComponent(txt_Log, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(15, Short.MAX_VALUE))
        );

        txt_Status.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        txt_Status.setForeground(new java.awt.Color(255, 255, 255));
        txt_Status.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        txt_Status.setText("Desconectado.");

        btn_Desconectar.setBackground(java.awt.Color.pink);
        btn_Desconectar.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        btn_Desconectar.setText("DESCONECTAR");
        btn_Desconectar.setEnabled(false);
        btn_Desconectar.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                btn_DesconectarMouseEntered(evt);
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                btn_DesconectarMouseExited(evt);
            }
        });
        btn_Desconectar.addActionListener(this::btn_DesconectarActionPerformed);

        btn_Conectar.setBackground(java.awt.Color.cyan);
        btn_Conectar.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        btn_Conectar.setText("CONECTAR");
        btn_Conectar.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                btn_ConectarMouseEntered(evt);
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                btn_ConectarMouseExited(evt);
            }
        });
        btn_Conectar.addActionListener(this::btn_ConectarActionPerformed);

        javax.swing.GroupLayout Tela_PrincipalLayout = new javax.swing.GroupLayout(Tela_Principal);
        Tela_Principal.setLayout(Tela_PrincipalLayout);
        Tela_PrincipalLayout.setHorizontalGroup(
            Tela_PrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Tela_PrincipalLayout.createSequentialGroup()
                .addGap(30, 30, 30)
                .addGroup(Tela_PrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addGroup(Tela_PrincipalLayout.createSequentialGroup()
                        .addComponent(txt_Titulo, javax.swing.GroupLayout.PREFERRED_SIZE, 182, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btn_Conectar, javax.swing.GroupLayout.PREFERRED_SIZE, 179, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(btn_Desconectar))
                    .addComponent(Painel_Log, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(Painel_Operacao, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(Painel_Conexao, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(txt_Status, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap(604, Short.MAX_VALUE))
        );
        Tela_PrincipalLayout.setVerticalGroup(
            Tela_PrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(Tela_PrincipalLayout.createSequentialGroup()
                .addGap(10, 10, 10)
                .addGroup(Tela_PrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(btn_Desconectar, javax.swing.GroupLayout.PREFERRED_SIZE, 46, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(Tela_PrincipalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(txt_Titulo, javax.swing.GroupLayout.PREFERRED_SIZE, 70, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(btn_Conectar, javax.swing.GroupLayout.PREFERRED_SIZE, 44, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addGap(9, 9, 9)
                .addComponent(Painel_Conexao, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(15, 15, 15)
                .addComponent(Painel_Operacao, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(27, 27, 27)
                .addComponent(Painel_Log, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(txt_Status, javax.swing.GroupLayout.PREFERRED_SIZE, 45, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
        );

        getContentPane().add(Tela_Principal);

        setSize(new java.awt.Dimension(608, 640));
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void btn_ConectarMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_ConectarMouseEntered
        hoverEntrou(btn_Conectar);
    }//GEN-LAST:event_btn_ConectarMouseEntered

    private void btn_ConectarMouseExited(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_ConectarMouseExited
        hoverSaiu(btn_Conectar, Color.cyan);
    }//GEN-LAST:event_btn_ConectarMouseExited

    private void btn_ConectarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btn_ConectarActionPerformed
        conectar();
    }//GEN-LAST:event_btn_ConectarActionPerformed

    private void btn_DesconectarMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_DesconectarMouseEntered
        hoverEntrou(btn_Desconectar);
    }//GEN-LAST:event_btn_DesconectarMouseEntered

    private void btn_DesconectarMouseExited(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_DesconectarMouseExited
        hoverSaiu(btn_Desconectar, Color.pink);
    }//GEN-LAST:event_btn_DesconectarMouseExited

    private void btn_DesconectarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btn_DesconectarActionPerformed
        desconectar();
    }//GEN-LAST:event_btn_DesconectarActionPerformed

    private void btn_ConsultarMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_ConsultarMouseEntered
        hoverEntrou(btn_Consultar);
    }//GEN-LAST:event_btn_ConsultarMouseEntered

    private void btn_ConsultarMouseExited(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_ConsultarMouseExited
        hoverSaiu(btn_Consultar, Color.cyan);
    }//GEN-LAST:event_btn_ConsultarMouseExited

    private void btn_ConsultarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btn_ConsultarActionPerformed
        if (lerConta().isEmpty()) {
            mostrarResultado("Informe o número da conta.", VERMELHO);
            return;
        }
        enviarSolicitacao("CONSULTAR;" + lerConta());
    }//GEN-LAST:event_btn_ConsultarActionPerformed

    private void btn_DepositarMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_DepositarMouseEntered
        hoverEntrou(btn_Depositar);
    }//GEN-LAST:event_btn_DepositarMouseEntered

    private void btn_DepositarMouseExited(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_DepositarMouseExited
        hoverSaiu(btn_Depositar, Color.green);
    }//GEN-LAST:event_btn_DepositarMouseExited

    private void btn_DepositarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btn_DepositarActionPerformed
        if (lerConta().isEmpty()) {
            mostrarResultado("Informe o número da conta.", VERMELHO);
            return;
        }
        enviarSolicitacao("DEPOSITAR;" + lerConta() + ";" + lerValor());
    }//GEN-LAST:event_btn_DepositarActionPerformed

    private void btn_SacarMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_SacarMouseEntered
        hoverEntrou(btn_Sacar);
    }//GEN-LAST:event_btn_SacarMouseEntered

    private void btn_SacarMouseExited(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_btn_SacarMouseExited
        hoverSaiu(btn_Sacar, Color.yellow);
    }//GEN-LAST:event_btn_SacarMouseExited

    private void btn_SacarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btn_SacarActionPerformed
        if (lerConta().isEmpty()) {
            mostrarResultado("Informe o número da conta.", VERMELHO);
            return;
        }
        enviarSolicitacao("SACAR;" + lerConta() + ";" + lerValor());
    }//GEN-LAST:event_btn_SacarActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPanel Painel_Conexao;
    private javax.swing.JPanel Painel_Log;
    private javax.swing.JPanel Painel_Operacao;
    private javax.swing.JPanel Tela_Principal;
    private javax.swing.JTextArea area_Log;
    private javax.swing.JTextField box_Conta;
    private javax.swing.JTextField box_Endereco;
    private javax.swing.JSpinner box_Porta;
    private javax.swing.JSpinner box_Valor;
    private javax.swing.JButton btn_Conectar;
    private javax.swing.JButton btn_Consultar;
    private javax.swing.JButton btn_Depositar;
    private javax.swing.JButton btn_Desconectar;
    private javax.swing.JButton btn_Sacar;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JLabel txt_Conta;
    private javax.swing.JLabel txt_Endereco;
    private javax.swing.JLabel txt_Log;
    private javax.swing.JLabel txt_Porta;
    private javax.swing.JLabel txt_Resultado;
    private javax.swing.JLabel txt_Status;
    private javax.swing.JLabel txt_Titulo;
    private javax.swing.JLabel txt_Valor;
    // End of variables declaration//GEN-END:variables
}