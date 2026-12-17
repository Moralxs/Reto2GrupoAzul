package interfaz;

import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            UI.instalar();
            new LoginFrame().setVisible(true);
        });
    }
}
