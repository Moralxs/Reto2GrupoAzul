package interfaz;

import java.awt.*;
import javax.swing.*;
import util.Registro;

class LoginFrame extends JFrame {
    LoginFrame() {
        super("Decasport ERP - Acceso");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        JTextField usuario = new JTextField(16);
        JPasswordField clave = new JPasswordField(16);
        JButton entrar = UI.boton("Entrar", true);
        entrar.addActionListener(e -> {
            // Provisional: solo comprueba que no estén vacíos
            if (usuario.getText().isBlank() || clave.getPassword().length == 0) {
                JOptionPane.showMessageDialog(this, "Escribe el usuario y la contraseña.");
                return;
            }
            Registro.anotar(usuario.getText().trim(), "Inicio de sesión");
            new MainFrame(usuario.getText().trim()).setVisible(true);
            dispose();
        });
        add(UI.formulario(new String[]{"Usuario", "Contraseña"}, new JComponent[]{usuario, clave}));
        JPanel pie = UI.fila(FlowLayout.CENTER, entrar);
        pie.setBorder(BorderFactory.createEmptyBorder(0, 0, 16, 0));
        add(pie, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(entrar);
        pack();
        setLocationRelativeTo(null);
    }
}
