package service;

import javax.swing.InputVerifier;
import javax.swing.JComponent;
import javax.swing.JTextField;
import javax.swing.JOptionPane;

/**
 *
 * @author CG3038751
 */
public class ValidadorNumerico extends InputVerifier {

    @Override
    public boolean verify(JComponent input) {
        JTextField campo = (JTextField) input;
        String texto = campo.getText().trim();

        try {
            Double.valueOf(texto);
            return true;
            
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(null, 
                "Por favor, digite apenas números válidos neste campo.", 
                "Entrada Inválida", 
                JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }
}
