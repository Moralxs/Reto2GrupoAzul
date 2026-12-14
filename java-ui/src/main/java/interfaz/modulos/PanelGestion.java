package interfaz.modulos;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import api.ApiCliente;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import interfaz.Estilo;
import interfaz.Tarea;
import modelo.Sesion;

/** Gestión: Alta, Baja de usuarios y consultas GET de pedidos (ventas) y partners. */
public class PanelGestion extends PanelModulo {

	private static final long serialVersionUID = 1L;

	private final JPanel resultado = new JPanel(new BorderLayout(0, 10));
	private final JLabel peticion = new JLabel(" ");

	public PanelGestion(Navegacion nav) {
		super("Gestión", "Alta, Baja y consultas a la API", "usuarios · ventas · partners");

		JPanel botones = new JPanel(new GridLayout(1, 4, 12, 0));
		botones.setOpaque(false);
		JButton alta = Estilo.boton("Alta");
		JButton baja = Estilo.boton("Baja");
		JButton pedidos = Estilo.botonSecundario("Pedidos (GET)");
		JButton partners = Estilo.botonSecundario("Partners (GET)");
		alta.addActionListener(e -> nav.ir(ALTA));
		baja.addActionListener(e -> mostrarBaja());
		pedidos.addActionListener(e -> mostrarPedidos());
		partners.addActionListener(e -> mostrarPartners());
		botones.add(alta);
		botones.add(baja);
		botones.add(pedidos);
		botones.add(partners);
		cuerpo.add(botones, BorderLayout.NORTH);

		resultado.setOpaque(false);
		peticion.setFont(new java.awt.Font(java.awt.Font.MONOSPACED, java.awt.Font.PLAIN, 13));
		cuerpo.add(resultado, BorderLayout.CENTER);
	}

	@Override
	public void alMostrar() {
		resultado.removeAll();
		resultado.revalidate();
		resultado.repaint();
	}

	private void mostrar(String textoPeticion, JTable tabla, JPanel acciones) {
		resultado.removeAll();
		peticion.setText(textoPeticion);
		resultado.add(peticion, BorderLayout.NORTH);
		resultado.add(Estilo.scroll(tabla), BorderLayout.CENTER);
		if (acciones != null) resultado.add(acciones, BorderLayout.SOUTH);
		resultado.revalidate();
		resultado.repaint();
	}

	// ---------- Baja ----------

	private void mostrarBaja() {
		Tarea.ejecutar(this, ApiCliente::usuarios, usuarios -> {
			DefaultTableModel m = Estilo.modelo("_id", "username", "rol", "activo");
			for (JsonElement e : usuarios) {
				JsonObject u = e.getAsJsonObject();
				m.addRow(new Object[] { u.get("_id").getAsInt(), txt(u, "username"), txt(u, "rol"), txt(u, "activo") });
			}
			JTable tabla = Estilo.tabla(m);
			JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
			acciones.setOpaque(false);
			JButton eliminar = Estilo.boton("Eliminar seleccionado");
			eliminar.setBackground(Estilo.ERROR);
			eliminar.addActionListener(ev -> eliminar(tabla, m));
			acciones.add(eliminar);
			mostrar("Usuarios (" + usuarios.size() + ")", tabla, acciones);
		});
	}

	private void eliminar(JTable tabla, DefaultTableModel m) {
		int fila = tabla.getSelectedRow();
		if (fila < 0) {
			JOptionPane.showMessageDialog(this, "Selecciona un usuario.");
			return;
		}
		int modeloFila = tabla.convertRowIndexToModel(fila);
		int id = (Integer) m.getValueAt(modeloFila, 0);
		String nombre = (String) m.getValueAt(modeloFila, 1);
		if (id == Sesion.getUsuarioId()) {
			JOptionPane.showMessageDialog(this, "No puedes eliminar tu propio usuario.");
			return;
		}
		int ok = JOptionPane.showConfirmDialog(this, "¿Eliminar el usuario " + nombre + "?", "Baja",
				JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
		if (ok != JOptionPane.YES_OPTION) return;
		Tarea.ejecutar(this, () -> {
			ApiCliente.borrarUsuario(id);
			return id;
		}, borrado -> {
			JsonObject doc = new JsonObject();
			doc.addProperty("_id", id);
			doc.addProperty("username", nombre);
			Sesion.registrar("Gestión › Baja", "usuarios", "deleteOne", doc);
			mostrarBaja();
		});
	}

	// ---------- Consultas ----------

	private void mostrarPedidos() {
		Tarea.ejecutar(this, ApiCliente::ventas, ventas -> {
			DefaultTableModel m = Estilo.modelo("_id", "cliente_id", "usuario_id", "fecha", "estado", "líneas", "total");
			for (JsonElement e : ventas) {
				JsonObject v = e.getAsJsonObject();
				int lineas = v.has("lineas") ? v.getAsJsonArray("lineas").size() : 0;
				m.addRow(new Object[] { v.get("_id").getAsInt(), txt(v, "cliente_id"), txt(v, "usuario_id"),
						txt(v, "fecha").replace('T', ' ').replaceAll("\\..*", ""), txt(v, "estado"), lineas,
						txt(v, "total") + " €" });
			}
			registrarGet("ventas", ventas);
			mostrar("GET /api/ventas  →  " + ventas.size() + " pedidos", Estilo.tabla(m), null);
		});
	}

	private void mostrarPartners() {
		Tarea.ejecutar(this, ApiCliente::partners, partners -> {
			DefaultTableModel m = Estilo.modelo("id", "CIF", "Nombre");
			for (JsonElement e : partners) {
				JsonObject p = e.getAsJsonObject();
				m.addRow(new Object[] { p.get("id").getAsInt(), txt(p, "cif"), txt(p, "nombre") });
			}
			registrarGet("partners", partners);
			mostrar("GET /api/partners  →  " + partners.size() + " partners", Estilo.tabla(m), null);
		});
	}

	private static void registrarGet(String coleccion, JsonArray datos) {
		JsonObject doc = new JsonObject();
		doc.addProperty("resultados", datos.size());
		Sesion.registrar("Gestión", coleccion, "GET /api/" + coleccion, doc);
	}
}
