package interfaz;

import java.awt.GridLayout;
import java.util.Arrays;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import api.ApiCliente;
import api.ApiException;
import com.google.gson.JsonObject;

/** Paso 1: registro. Crea un usuario con rol CLIENTE y su ficha en clientes. */
class PanelRegistro extends PanelAcceso {

	private static final long serialVersionUID = 1L;

	private final JTextField usuario = new JTextField();
	private final JPasswordField password = new JPasswordField();
	private final JPasswordField repetir = new JPasswordField();
	private final JTextField razonSocial = new JTextField();
	private final JTextField nif = new JTextField();

	PanelRegistro(PaginaInicio ventana) {
		super("Crear cuenta", "Paso 1 de 2 · Regístrate antes de iniciar sesión");

		agregar(Estilo.campo("Usuario", usuario));
		agregar(Estilo.campo("Contraseña", password));
		agregar(Estilo.campo("Repetir contraseña", repetir));
		JPanel fila = new JPanel(new GridLayout(1, 2, 10, 0));
		fila.setOpaque(false);
		fila.add(Estilo.campo("Razón social", razonSocial));
		fila.add(Estilo.campo("NIF", nif));
		agregar(fila);
		agregar(mensaje);

		JButton registrar = Estilo.boton("Registrarse");
		JButton yaTengo = Estilo.botonSecundario("Ya tengo cuenta · Iniciar sesión");
		agregarBoton(registrar);
		agregarBoton(yaTengo);

		registrar.addActionListener(e -> registrar(ventana, registrar));
		yaTengo.addActionListener(e -> ventana.mostrarLogin(usuario.getText().trim(), null));
	}

	private void registrar(PaginaInicio ventana, JButton boton) {
		String u = usuario.getText().trim();
		char[] p1 = password.getPassword();
		char[] p2 = repetir.getPassword();
		if (u.isEmpty() || p1.length == 0 || razonSocial.getText().isBlank() || nif.getText().isBlank()) {
			error("Rellena todos los campos.");
			return;
		}
		if (!Arrays.equals(p1, p2)) {
			error("Las contraseñas no coinciden.");
			return;
		}
		String pass = new String(p1);
		boton.setEnabled(false);
		aviso("Creando cuenta…");
		Tarea.ejecutar(this, () -> {
			try {
				return ApiCliente.registrar(u, pass, razonSocial.getText().trim(), nif.getText().trim());
			} catch (ApiException ex) {
				JsonObject fallo = new JsonObject();
				fallo.addProperty("error", ex.getMessage());
				return fallo;
			}
		}, r -> {
			boton.setEnabled(true);
			if (r.has("error")) {
				error(r.get("error").getAsString());
				return;
			}
			password.setText("");
			repetir.setText("");
			aviso(" ");
			ventana.mostrarLogin(u, "Cuenta creada. Ya puedes iniciar sesión.");
		});
	}
}
