package app;

import java.sql.SQLException;
import view.Tela_Inicial;

/**
 *
 * @author CG3038751
 */
public class Main {

    public static void main(String[] args) throws SQLException {
        Tela_Inicial ti = new Tela_Inicial();  
        ti.setLocation(0, 0);
        ti.setVisible(true);
    }
    
}
