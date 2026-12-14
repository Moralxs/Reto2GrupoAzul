package interfaz.modulos;

import java.awt.BorderLayout;
import java.awt.Dimension;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import api.ApiCliente;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import interfaz.Estilo;
import interfaz.Tarea;
import modelo.Sesion;

/** Alta de usuarios con uno de los roles de la colección roles. */
public class PanelAlta extends PanelModulo {

	private static final long serialVersionUID = 1L;
	private static final String CLIENTE = "CLIENTE";

	private final JTextField username = new JTextField();
	private final JPasswordField password = new JPasswordField();
	private final JComboBox<Opcion> rol = new JComboBox<>();
	private final JComboBox<Opcion> cliente = new JComboBox<>();
	private final JPanel campoCliente = Estilo.campo("Cliente asociado (cliente_id)", cliente);
	private final JCheckBox activo = new JCheckBox("activo", true);
	private final JLabel mensaje = new JLabel(" ");

	public PanelAlta() {
		super("Alta", "Dar de alta usuarios con rol", "usuarios · roles");

		JPanel form = Estilo.panelTarjeta(null);
		form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
		form.add(Estilo.campo("Usuario (username)", username));
		form.add(Box.createVerticalStrut(10));
		form.add(Estilo.campo("Contraseña inicial", password));
		form.add(Box.createVerticalStrut(10));
		form.add(Estilo.campo("Rol (rol_id)", rol));
		form.add(Box.createVerticalStrut(10));
		form.add(campoCliente);
		form.add(Box.createVerticalStrut(10));
		activo.setOpaque(false);
		activo.setFont(Estilo.NORMAL);
		form.add(activo);
		form.add(Box.createVerticalStrut(12));
		JButton alta = Estilo.boton("Dar de alta");
		alta.addActionListener(e -> darAlta(alta));
		form.add(alta);
		form.add(Box.createVerticalStrut(10));
		mensaje.setFont(Estilo.PEQUENA);
		form.add(mensaje);

		rol.addActionListener(e -> actualizarCliente());

		JPanel contenedor = new JPanel(new BorderLayout());
		contenedor.setOpaque(false);
		form.setMaximumSize(new Dimension(460, Integer.MAX_VALUE));
		contenedor.add(form, BorderLayout.WEST);
		form.setPreferredSize(new Dimension(460, 470));
		cuerpo.add(contenedor, BorderLayout.NORTH);
	}

	@Override
	public void alMostrar() {
		Tarea.ejecutar(this, () -> new JsonArray[] { ApiCliente.roles(), ApiCliente.clientes() }, r -> {
			rol.removeAllItems();
			for (JsonElement e : r[0]) {
				JsonObject o = e.getAsJsonObject();
				rol.addItem(new Opcion(o.get("_id").getAsInt(), txt(o, "nombre")));
			}
			cliente.removeAllItems();
			for (JsonElement e : r[1]) {
				JsonObject o = e.getAsJsonObject();
				cliente.addItem(new Opcion(o.get("_id").getAsInt(), txt(o, "razon_social")));
			}
			actualizarCliente();
		});
	}

	private void actualizarCliente() {
		Opcion r = (Opcion) rol.getSelectedItem();
		campoCliente.setVisible(r != null && CLIENTE.equals(r.nombre));
	}

	private void darAlta(JButton boton) {
		Opcion r = (Opcion) rol.getSelectedItem();
		String pass = new String(password.getPassword());
		if (username.getText().isBlank() || pass.isEmpty() || r == null) {
			error("Rellena usuario, contraseña y rol.");
			return;
		}
		JsonObject u = new JsonObject();
		u.addProperty("username", username.getText().trim());
		u.addProperty("password", pass);
		u.addProperty("rol_id", r.id);
		u.addProperty("activo", activo.isSelected());
		if (CLIENTE.equals(r.nombre)) {
			Opcion c = (Opcion) cliente.getSelectedItem();
			if (c == null) {
				error("Un usuario CLIENTE necesita un cliente asociado.");
				return;
			}
			u.addProperty("cliente_id", c.id);
		}
		boton.setEnabled(false);
		Tarea.ejecutar(this, () -> {
			try {
				return ApiCliente.crearUsuario(u);
			} finally {
				javax.swing.SwingUtilities.invokeLater(() -> boton.setEnabled(true));
			}
		}, creado -> {
			Sesion.registrar("Alta", "usuarios", "insertOne", creado);
			mensaje.setForeground(Estilo.OK);
			mensaje.setText("Usuario " + txt(creado, "username") + " creado con rol " + txt(creado, "rol") + ".");
			username.setText("");
			password.setText("");
		});
	}

	private void error(String texto) {
		mensaje.setForeground(Estilo.ERROR);
		mensaje.setText(texto);
	}

	private record Opcion(int id, String nombre) {
		@Override
		public String toString() {
			return id + " · " + nombre;
		}
	}
}
