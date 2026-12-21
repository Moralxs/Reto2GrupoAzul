package interfaz;

import java.awt.*;
import javax.swing.*;
import util.Sesion;

class LoginFrame extends JFrame {
    LoginFrame() {
        super("Decasport ERP - Acceso");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        JTextField usuario = new JTextField(16);
        JPasswordField clave = new JPasswordField(16);
        JButton entrar = UI.boton("Entrar", true);
        entrar.addActionListener(e -> {
            if (usuario.getText().isBlank() || clave.getPassword().length == 0) {
                JOptionPane.showMessageDialog(this, "Escribe el usuario y la contraseña.");
                return;
            }
            // Provisional: la API aún no tiene usuarios, así que se valida contra la lista de comerciales.
            // El id del comercial es el usuario_id que se manda en clientes y pedidos.
            var comercial = Comerciales.buscar(usuario.getText().trim());
            if (comercial.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Usuario desconocido. Prueba con: "
                        + String.join(", ", Comerciales.TODOS.stream().map(Comerciales.Comercial::usuario).toList()));
                return;
            }
            Sesion.iniciar(comercial.get().nombre(), comercial.get().id());
            Sesion.anotar("Inicio de sesión");
            new MainFrame().setVisible(true);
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
