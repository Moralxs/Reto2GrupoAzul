package interfaz;

import api.ApiClient;
import erp.Usuarios;
import java.awt.*;
import java.util.Arrays;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import util.Config;
import util.Sesion;

/**
 * Acceso. Valida usuario y contraseña contra erp.Usuarios (en memoria, con hash).
 * Sin sesión no se abre ninguna pantalla interna. Al arrancar comprueba si la API responde.
 */
class LoginFrame extends JFrame {
    private final JLabel error = new JLabel(" ");
    private final JLabel estadoApi = new JLabel("Comprobando conexión con la API…", SwingConstants.CENTER);

    LoginFrame() {
        super("Decasport ERP - Acceso");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        JTextField usuario = new JTextField(18);
        JPasswordField clave = new JPasswordField(18);
        usuario.getAccessibleContext().setAccessibleName("Usuario");
        clave.getAccessibleContext().setAccessibleName("Contraseña");
        JButton entrar = UI.boton("Entrar", true);
        UI.ayuda(entrar, "Comprobar usuario y contraseña", 'E');
        error.setForeground(UI.ERROR);
        entrar.addActionListener(e -> entrar(usuario, clave));

        JPanel cuerpo = new JPanel(new BorderLayout(0, 8));
        cuerpo.setBackground(Color.WHITE);
        cuerpo.setBorder(new EmptyBorder(20, 30, 16, 30));
        ImageIcon logo = UI.logo(320);
        if (logo != null) cuerpo.add(new JLabel(logo), BorderLayout.NORTH);
        JPanel form = UI.formulario(new String[]{"Usuario", "Contraseña"}, new JComponent[]{usuario, clave});
        form.setOpaque(false);
        ((JLabel) form.getComponent(0)).setDisplayedMnemonic('U');
        ((JLabel) form.getComponent(2)).setDisplayedMnemonic('C');
        cuerpo.add(form);
        JPanel pie = new JPanel(new GridLayout(0, 1, 0, 6));
        pie.setOpaque(false);
        error.setHorizontalAlignment(SwingConstants.CENTER);
        pie.add(error);
        pie.add(UI.fila(FlowLayout.CENTER, entrar));
        estadoApi.setForeground(Color.GRAY);
        pie.add(estadoApi);
        cuerpo.add(pie, BorderLayout.SOUTH);
        add(cuerpo);
        getRootPane().setDefaultButton(entrar);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
        comprobarApi();
    }

    private void entrar(JTextField usuario, JPasswordField clave) {
        char[] c = clave.getPassword();
        try {
            if (usuario.getText().isBlank() || c.length == 0) {
                mostrarError("Escribe el usuario y la contraseña.", usuario.getText().isBlank() ? usuario : clave);
                return;
            }
            Usuarios.Cuenta cuenta = Usuarios.autenticar(usuario.getText(), c);
            Sesion.iniciar(cuenta);
            Sesion.anotar("Inicio de sesión (" + cuenta.rol() + ")");
            new MainFrame().setVisible(true);
            dispose();
        } catch (SecurityException e) {
            util.Registro.anotar(usuario.getText().trim(), "Intento de acceso fallido");
            clave.setText("");
            mostrarError(e.getMessage(), clave);
        } finally {
            Arrays.fill(c, ' ');   // la contraseña no se queda en memoria más de lo necesario
        }
    }

    private void mostrarError(String texto, JComponent foco) {
        error.setText(texto);
        error.getAccessibleContext().setAccessibleDescription(texto);
        foco.requestFocusInWindow();
    }

    /** Prueba de arranque: avisa si la API no responde, pero deja entrar (CRM y presupuestos son locales). */
    private void comprobarApi() {
        UI.enSegundoPlano(this, "Error", () -> new ApiClient().salud(), ok -> {
            estadoApi.setText(ok ? "● API conectada" : "● API sin conexión: pedidos y catálogo no estarán disponibles");
            estadoApi.setForeground(ok ? UI.OK : UI.ERROR);
            estadoApi.setToolTipText(Config.get("api.url", ApiClient.URL_POR_DEFECTO));
        });
    }
}
