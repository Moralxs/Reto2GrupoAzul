package interfaz.modulos;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.GridLayout;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;

import interfaz.Estilo;

/** Menú de inicio: un acceso por módulo. */
public class PanelMenu extends PanelModulo {

	private static final long serialVersionUID = 1L;

	private final Map<String, JButton> accesos = new LinkedHashMap<>();
	private final JPanel rejilla = new JPanel(new GridLayout(0, 3, 16, 16));

	public PanelMenu(Navegacion nav) {
		super("Inicio", "Menú principal", null);
		rejilla.setOpaque(false);
		acceso(nav, AGENDA, "Agenda", "Programa y consulta reuniones con los partners.");
		acceso(nav, PARTNERS, "Partners", "Datos de los socios: id, CIF y nombre.");
		acceso(nav, PEDIDOS, "Pedidos", "Carrito del cliente con lo elegido en el Catálogo.");
		acceso(nav, ENVIAR, "Enviar a delegación", "Exporta los cambios en JSON y avisa por correo.");
		acceso(nav, ALTA, "Alta", "Crea usuarios y asígnales un rol.");
		acceso(nav, GESTION, "Gestión", "Alta, Baja y consultas de pedidos y partners.");
		acceso(nav, CATALOGO, "Catálogo", "Artículos disponibles para añadir al pedido.");
		JPanel arriba = new JPanel(new BorderLayout());
		arriba.setOpaque(false);
		arriba.add(rejilla, BorderLayout.NORTH);
		cuerpo.add(arriba, BorderLayout.CENTER);
	}

	private void acceso(Navegacion nav, String id, String titulo, String descripcion) {
		JButton b = new JButton("<html><div style='width:180px'><b style='font-size:13px'>" + titulo
				+ "</b><br><span style='color:#4A5873'>" + descripcion + "</span></div></html>");
		b.setHorizontalAlignment(JButton.LEFT);
		b.setVerticalAlignment(JButton.TOP);
		b.setFont(Estilo.NORMAL);
		b.setBackground(Color.WHITE);
		b.setFocusPainted(false);
		b.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createMatteBorder(4, 1, 1, 1, Estilo.NARANJA),
				BorderFactory.createEmptyBorder(16, 16, 16, 16)));
		b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		b.addActionListener(e -> nav.ir(id));
		accesos.put(id, b);
		rejilla.add(b);
	}

	/** Oculta Alta y Gestión a quien no es ADMIN. */
	public void configurar(boolean admin) {
		accesos.get(ALTA).setVisible(admin);
		accesos.get(GESTION).setVisible(admin);
	}
}
