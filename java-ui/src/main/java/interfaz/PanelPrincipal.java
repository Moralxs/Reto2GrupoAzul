package interfaz;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import interfaz.modulos.Modulo;
import interfaz.modulos.PanelAgenda;
import interfaz.modulos.PanelAlta;
import interfaz.modulos.PanelCatalogo;
import interfaz.modulos.PanelEnviar;
import interfaz.modulos.PanelGestion;
import interfaz.modulos.PanelMenu;
import interfaz.modulos.PanelPartners;
import interfaz.modulos.PanelPedidos;
import modelo.Sesion;

/** Cabecera con logo y usuario, menú lateral y la zona donde se abren los módulos. */
class PanelPrincipal extends JPanel implements Modulo.Navegacion {

	private static final long serialVersionUID = 1L;

	/** Módulos que solo ve un usuario ADMIN. */
	private static final java.util.Set<String> SOLO_ADMIN = java.util.Set.of(Modulo.ALTA, Modulo.GESTION);

	private final CardLayout tarjetas = new CardLayout();
	private final JPanel zona = new JPanel(tarjetas);
	private final Map<String, Modulo> modulos = new LinkedHashMap<>();
	private final Map<String, JButton> botones = new LinkedHashMap<>();
	private final JLabel lblUsuario = new JLabel();

	PanelPrincipal(PaginaInicio ventana) {
		super(new BorderLayout());
		setBackground(Estilo.FONDO);

		// Cabecera
		JPanel cabecera = new JPanel(new BorderLayout());
		cabecera.setBackground(Color.WHITE);
		cabecera.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createMatteBorder(0, 0, 3, 0, Estilo.NARANJA),
				BorderFactory.createEmptyBorder(6, 16, 6, 16)));
		cabecera.add(Estilo.logo(140), BorderLayout.WEST);
		JPanel derecha = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 8));
		derecha.setOpaque(false);
		lblUsuario.setFont(Estilo.NORMAL);
		lblUsuario.setForeground(Estilo.TEXTO);
		JButton salir = Estilo.botonSecundario("Cerrar sesión");
		salir.addActionListener(e -> ventana.cerrarSesion());
		derecha.add(lblUsuario);
		derecha.add(salir);
		cabecera.add(derecha, BorderLayout.EAST);
		add(cabecera, BorderLayout.NORTH);

		// Módulos
		registrar(Modulo.INICIO, "Inicio", new PanelMenu(this));
		registrar(Modulo.AGENDA, "Agenda", new PanelAgenda());
		registrar(Modulo.PARTNERS, "Partners", new PanelPartners());
		registrar(Modulo.PEDIDOS, "Pedidos", new PanelPedidos(this));
		registrar(Modulo.ENVIAR, "Enviar a delegación", new PanelEnviar());
		registrar(Modulo.ALTA, "Alta", new PanelAlta());
		registrar(Modulo.GESTION, "Gestión", new PanelGestion(this));
		registrar(Modulo.CATALOGO, "Catálogo", new PanelCatalogo());

		// Menú lateral
		JPanel menu = new JPanel();
		menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
		menu.setBackground(Color.WHITE);
		menu.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createMatteBorder(0, 0, 0, 1, Estilo.BORDE),
				BorderFactory.createEmptyBorder(14, 10, 14, 10)));
		menu.setPreferredSize(new Dimension(210, 0));
		for (JButton b : botones.values()) {
			menu.add(b);
			menu.add(Box.createVerticalStrut(4));
		}
		add(menu, BorderLayout.WEST);
		add(zona, BorderLayout.CENTER);
	}

	private void registrar(String id, String etiqueta, JPanel panel) {
		modulos.put(id, (Modulo) panel);
		zona.add(panel, id);
		JButton b = new JButton(etiqueta);
		b.setHorizontalAlignment(SwingConstants.LEFT);
		b.setFont(Estilo.NORMAL);
		b.setFocusPainted(false);
		b.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
		b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
		b.setContentAreaFilled(true);
		b.setOpaque(true);
		b.addActionListener(e -> ir(id));
		botones.put(id, b);
	}

	/** Se llama justo después de iniciar sesión. */
	void alEntrar() {
		lblUsuario.setText("Sesión: " + Sesion.getUsername() + " (" + Sesion.getRol() + ")");
		boolean admin = Sesion.esAdmin();
		for (String id : SOLO_ADMIN) botones.get(id).setVisible(admin);
		((interfaz.modulos.PanelMenu) modulos.get(Modulo.INICIO)).configurar(admin);
		ir(Modulo.INICIO);
	}

	@Override
	public void ir(String id) {
		if (SOLO_ADMIN.contains(id) && !Sesion.esAdmin()) return;
		for (Map.Entry<String, JButton> e : botones.entrySet()) {
			boolean activo = e.getKey().equals(id);
			e.getValue().setBackground(activo ? Estilo.AZUL_CLARO : Color.WHITE);
			e.getValue().setForeground(activo ? Estilo.AZUL : Estilo.TEXTO);
			e.getValue().setFont(Estilo.NORMAL.deriveFont(activo ? Font.BOLD : Font.PLAIN));
		}
		tarjetas.show(zona, id);
		modulos.get(id).alMostrar();
	}
}
