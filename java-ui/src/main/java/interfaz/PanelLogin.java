package interfaz;

import javax.swing.JButton;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import api.ApiCliente;
import api.ApiException;
import com.google.gson.JsonObject;
import modelo.Sesion;

/** Paso 2: inicio de sesión contra la API (scrypt + usuario activo). */
class PanelLogin extends PanelAcceso {

	private static final long serialVersionUID = 1L;

	private final JTextField usuario = new JTextField();
	private final JPasswordField password = new JPasswordField();

	PanelLogin(PaginaInicio ventana) {
		super("Iniciar sesión", "Paso 2 de 2 · Accede con tu usuario");

		agregar(Estilo.campo("Usuario", usuario));
		agregar(Estilo.campo("Contraseña", password));
		agregar(mensaje);

		JButton entrar = Estilo.boton("Entrar");
		JButton volver = Estilo.botonSecundario("Volver al registro");
		agregarBoton(entrar);
		agregarBoton(volver);

		entrar.addActionListener(e -> entrar(ventana, entrar));
		password.addActionListener(e -> entrar(ventana, entrar));
		volver.addActionListener(e -> ventana.mostrarRegistro());
	}

	void preparar(String nombre, String textoAviso) {
		usuario.setText(nombre == null ? "" : nombre);
		password.setText("");
		aviso(textoAviso);
	}

	private void entrar(PaginaInicio ventana, JButton boton) {
		String u = usuario.getText().trim();
		String p = new String(password.getPassword());
		if (u.isEmpty() || p.isEmpty()) {
			error("Introduce usuario y contraseña.");
			return;
		}
		boton.setEnabled(false);
		Tarea.ejecutar(this, () -> {
			try {
				return ApiCliente.login(u, p);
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
			aviso(" ");
			Sesion.iniciar(r);
			ventana.entrar();
		});
	}
}
