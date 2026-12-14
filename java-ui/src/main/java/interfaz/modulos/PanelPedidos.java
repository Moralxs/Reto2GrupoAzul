package interfaz.modulos;

import java.awt.BorderLayout;
import java.awt.FlowLayout;

import javax.swing.JButton;
import javax.swing.JComboBox;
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
import modelo.LineaCarrito;
import modelo.Sesion;

/** Carrito del cliente. Al confirmar se crea un documento en ventas con sus líneas. */
public class PanelPedidos extends PanelModulo {

	private static final long serialVersionUID = 1L;
	private static final double IVA = 0.21;

	private final DefaultTableModel modelo = Estilo.modelo("producto_id", "SKU", "Artículo", "Cantidad", "Precio", "Subtotal");
	private final JTable tabla = Estilo.tabla(modelo);
	private final JLabel totales = Estilo.texto(" ");
	private final JComboBox<Cliente> cliente = new JComboBox<>();
	private final JPanel filaCliente = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));

	public PanelPedidos(Navegacion nav) {
		super("Pedidos", "Carrito del cliente", "ventas");

		filaCliente.setOpaque(false);
		filaCliente.add(Estilo.texto("Cliente del pedido:"));
		filaCliente.add(cliente);
		cuerpo.add(filaCliente, BorderLayout.NORTH);
		cuerpo.add(Estilo.scroll(tabla), BorderLayout.CENTER);

		JPanel pie = new JPanel(new BorderLayout());
		pie.setOpaque(false);
		pie.add(totales, BorderLayout.WEST);
		JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
		acciones.setOpaque(false);
		JButton catalogo = Estilo.botonSecundario("Ir al Catálogo");
		JButton quitar = Estilo.botonSecundario("Quitar seleccionado");
		JButton confirmar = Estilo.boton("Confirmar pedido");
		catalogo.addActionListener(e -> nav.ir(CATALOGO));
		quitar.addActionListener(e -> quitar());
		confirmar.addActionListener(e -> confirmar(confirmar));
		acciones.add(catalogo);
		acciones.add(quitar);
		acciones.add(confirmar);
		pie.add(acciones, BorderLayout.EAST);
		cuerpo.add(pie, BorderLayout.SOUTH);
	}

	@Override
	public void alMostrar() {
		pintar();
		boolean necesitaCliente = Sesion.getClienteId() == null;
		filaCliente.setVisible(necesitaCliente);
		if (necesitaCliente) {
			Tarea.ejecutar(this, ApiCliente::clientes, lista -> {
				cliente.removeAllItems();
				for (JsonElement e : lista) {
					JsonObject c = e.getAsJsonObject();
					cliente.addItem(new Cliente(c.get("_id").getAsInt(), txt(c, "razon_social")));
				}
			});
		}
	}

	private void pintar() {
		modelo.setRowCount(0);
		double base = 0;
		int unidades = 0;
		for (LineaCarrito l : Sesion.getCarrito()) {
			modelo.addRow(new Object[] { l.getProductoId(), l.getSku(), l.getNombre(), l.getCantidad(),
					Estilo.euros(l.getPrecio()), Estilo.euros(l.getSubtotal()) });
			base += l.getSubtotal();
			unidades += l.getCantidad();
		}
		totales.setText(unidades == 0 ? "El carrito está vacío. Añade artículos desde el Catálogo."
				: unidades + " unidades · Base " + Estilo.euros(base) + " · Total con IVA " + Estilo.euros(base * (1 + IVA)));
	}

	private void quitar() {
		int fila = tabla.getSelectedRow();
		if (fila < 0) return;
		int id = (Integer) modelo.getValueAt(tabla.convertRowIndexToModel(fila), 0);
		Sesion.quitarDelCarrito(id);
		JsonObject doc = new JsonObject();
		doc.addProperty("producto_id", id);
		Sesion.registrar("Pedidos", "ventas", "quitar_del_carrito", doc);
		pintar();
	}

	private void confirmar(JButton boton) {
		if (Sesion.getCarrito().isEmpty()) {
			JOptionPane.showMessageDialog(this, "El carrito está vacío.");
			return;
		}
		Integer clienteId = Sesion.getClienteId();
		if (clienteId == null) {
			Cliente c = (Cliente) cliente.getSelectedItem();
			if (c == null) {
				JOptionPane.showMessageDialog(this, "Elige el cliente del pedido.");
				return;
			}
			clienteId = c.id;
		}
		JsonObject venta = new JsonObject();
		venta.addProperty("cliente_id", clienteId);
		venta.addProperty("usuario_id", Sesion.getUsuarioId());
		JsonArray lineas = new JsonArray();
		for (LineaCarrito l : Sesion.getCarrito()) {
			JsonObject o = new JsonObject();
			o.addProperty("producto_id", l.getProductoId());
			o.addProperty("cantidad", l.getCantidad());
			lineas.add(o);
		}
		venta.add("lineas", lineas);

		boton.setEnabled(false);
		Tarea.ejecutar(this, () -> {
			try {
				return ApiCliente.crearVenta(venta);
			} finally {
				javax.swing.SwingUtilities.invokeLater(() -> boton.setEnabled(true));
			}
		}, creada -> {
			Sesion.registrar("Pedidos", "ventas", "insertOne", creada);
			Sesion.vaciarCarrito();
			pintar();
			JOptionPane.showMessageDialog(this, "Pedido " + creada.get("_id").getAsInt() + " confirmado. Total: "
					+ txt(creada, "total") + " €");
		});
	}

	private record Cliente(int id, String nombre) {
		@Override
		public String toString() {
			return id + " · " + nombre;
		}
	}
}
