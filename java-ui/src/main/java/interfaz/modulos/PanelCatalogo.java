package interfaz.modulos;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

import api.ApiCliente;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import interfaz.Estilo;
import interfaz.Tarea;
import modelo.Sesion;

/** Catálogo de artículos disponibles (colección productos). Cada artículo se añade al carrito. */
public class PanelCatalogo extends PanelModulo {

	private static final long serialVersionUID = 1L;

	private final JPanel rejilla = new JPanel(new GridLayout(0, 3, 14, 14));
	private final JLabel estado = Estilo.texto(" ");

	public PanelCatalogo() {
		super("Catálogo", "Artículos disponibles para el cliente", "productos");
		rejilla.setOpaque(false);
		JPanel arriba = new JPanel(new BorderLayout());
		arriba.setOpaque(false);
		arriba.add(rejilla, BorderLayout.NORTH);
		javax.swing.JScrollPane scroll = Estilo.scroll(arriba);
		scroll.setBorder(null);
		scroll.getViewport().setBackground(Estilo.FONDO);
		cuerpo.add(scroll, BorderLayout.CENTER);
		cuerpo.add(estado, BorderLayout.SOUTH);
	}

	@Override
	public void alMostrar() {
		Tarea.ejecutar(this, ApiCliente::productos, this::pintar);
	}

	private void pintar(JsonArray productos) {
		rejilla.removeAll();
		for (JsonElement e : productos) rejilla.add(tarjeta(e.getAsJsonObject()));
		if (productos.isEmpty()) estado.setText("No hay productos en la colección.");
		rejilla.revalidate();
		rejilla.repaint();
	}

	private JPanel tarjeta(JsonObject p) {
		int id = p.get("_id").getAsInt();
		String sku = txt(p, "sku");
		String nombre = txt(p, "nombre");
		double precio = Double.parseDouble(txt(p, "precio_venta"));
		int stock = p.get("stock_actual").getAsInt();
		int minimo = p.get("stock_minimo").getAsInt();

		JPanel t = new JPanel();
		t.setLayout(new BoxLayout(t, BoxLayout.Y_AXIS));
		t.setBackground(Color.WHITE);
		t.setBorder(Estilo.tarjeta());
		JLabel lNombre = new JLabel(nombre);
		lNombre.setFont(Estilo.SUBTITULO);
		t.add(lNombre);
		t.add(Box.createVerticalStrut(4));
		t.add(Estilo.texto("SKU " + sku));
		JLabel lPrecio = new JLabel(Estilo.euros(precio));
		lPrecio.setFont(Estilo.NORMAL.deriveFont(Font.BOLD));
		lPrecio.setForeground(Estilo.AZUL);
		t.add(lPrecio);
		JLabel lStock = Estilo.texto(stock <= 0 ? "Sin stock" : "Stock: " + stock + (stock <= minimo ? " (bajo)" : ""));
		if (stock <= minimo) lStock.setForeground(Estilo.ERROR);
		t.add(lStock);
		t.add(Box.createVerticalStrut(10));
		JButton anadir = Estilo.boton("Añadir al pedido");
		anadir.setEnabled(stock > 0);
		anadir.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
		anadir.addActionListener(ev -> {
			Sesion.anadirAlCarrito(id, sku, nombre, precio);
			Sesion.registrar("Catálogo", "ventas", "añadir_al_carrito", lineaJson(id, sku));
			estado.setText("Añadido: " + nombre + ". Revisa el carrito en Pedidos.");
		});
		t.add(anadir);
		t.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Estilo.BORDE),
				BorderFactory.createEmptyBorder(14, 14, 14, 14)));
		return t;
	}

	private static JsonObject lineaJson(int id, String sku) {
		JsonObject o = new JsonObject();
		o.addProperty("producto_id", id);
		o.addProperty("sku", sku);
		return o;
	}
}
