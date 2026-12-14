package interfaz;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;

import javax.imageio.ImageIO;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableModel;

/** Colores, fuentes y componentes con el estilo de DecaSport. */
public final class Estilo {

	public static final Color AZUL = new Color(0x1A5DAB);
	public static final Color AZUL_OSCURO = new Color(0x123F75);
	public static final Color AZUL_CLARO = new Color(0xE8F0FA);
	public static final Color NARANJA = new Color(0xF37A1F);
	public static final Color FONDO = new Color(0xF6F8FB);
	public static final Color BORDE = new Color(0xD5DDE8);
	public static final Color TEXTO = new Color(0x1F2A3D);
	public static final Color TEXTO_SUAVE = new Color(0x4A5873);
	public static final Color ERROR = new Color(0xB42318);
	public static final Color OK = new Color(0x1E6B3A);

	public static final Font TITULO = new Font("SansSerif", Font.BOLD, 22);
	public static final Font SUBTITULO = new Font("SansSerif", Font.BOLD, 16);
	public static final Font NORMAL = new Font("SansSerif", Font.PLAIN, 14);
	public static final Font PEQUENA = new Font("SansSerif", Font.PLAIN, 12);

	private Estilo() {
	}

	public static JButton boton(String texto) {
		JButton b = new JButton(texto);
		b.setFont(NORMAL.deriveFont(Font.BOLD));
		b.setBackground(AZUL);
		b.setForeground(Color.WHITE);
		b.setFocusPainted(false);
		b.setOpaque(true);
		b.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
		b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		return b;
	}

	public static JButton botonSecundario(String texto) {
		JButton b = new JButton(texto);
		b.setFont(NORMAL);
		b.setBackground(Color.WHITE);
		b.setForeground(TEXTO);
		b.setFocusPainted(false);
		b.setOpaque(true);
		b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0xB8C4D4)),
				BorderFactory.createEmptyBorder(9, 16, 9, 16)));
		b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		return b;
	}

	public static JLabel titulo(String texto) {
		JLabel l = new JLabel(texto);
		l.setFont(TITULO);
		l.setForeground(AZUL);
		return l;
	}

	public static JLabel texto(String texto) {
		JLabel l = new JLabel(texto);
		l.setFont(NORMAL);
		l.setForeground(TEXTO_SUAVE);
		return l;
	}

	public static Border tarjeta() {
		return BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDE),
				BorderFactory.createEmptyBorder(16, 16, 16, 16));
	}

	/** Panel blanco con borde, para formularios y listas. */
	public static JPanel panelTarjeta(java.awt.LayoutManager layout) {
		JPanel p = new JPanel(layout);
		p.setBackground(Color.WHITE);
		p.setBorder(tarjeta());
		return p;
	}

	/** Etiqueta encima de un campo, en un bloque. */
	public static JPanel campo(String etiqueta, JComponent componente) {
		JPanel p = new JPanel(new BorderLayout(0, 4));
		p.setOpaque(false);
		JLabel l = new JLabel(etiqueta);
		l.setFont(PEQUENA.deriveFont(Font.BOLD));
		l.setForeground(new Color(0x3B4A63));
		l.setLabelFor(componente);
		componente.setFont(NORMAL);
		componente.setPreferredSize(new Dimension(componente.getPreferredSize().width, 34));
		p.add(l, BorderLayout.NORTH);
		p.add(componente, BorderLayout.CENTER);
		p.setAlignmentX(Component.LEFT_ALIGNMENT);
		p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
		return p;
	}

	/** Tabla de solo lectura con su modelo. */
	public static JTable tabla(DefaultTableModel modelo) {
		JTable t = new JTable(modelo);
		t.setFont(NORMAL);
		t.setRowHeight(28);
		t.getTableHeader().setFont(PEQUENA.deriveFont(Font.BOLD));
		t.getTableHeader().setReorderingAllowed(false);
		t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		t.setFillsViewportHeight(true);
		t.setAutoCreateRowSorter(true);
		return t;
	}

	public static DefaultTableModel modelo(String... columnas) {
		return new DefaultTableModel(columnas, 0) {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isCellEditable(int fila, int columna) {
				return false;
			}
		};
	}

	public static JScrollPane scroll(Component c) {
		JScrollPane s = new JScrollPane(c);
		s.setBorder(BorderFactory.createLineBorder(BORDE));
		s.getVerticalScrollBar().setUnitIncrement(16);
		return s;
	}

	/** Logo de DecaSport (src/main/resources/decasport.jpg) recortado y escalado al ancho indicado. */
	public static JLabel logo(int ancho) {
		URL url = Estilo.class.getResource("/decasport.jpg");
		BufferedImage imagen = null;
		try {
			imagen = url == null ? null : ImageIO.read(url);
		} catch (IOException e) {
			imagen = null;
		}
		if (imagen == null) {
			JLabel l = new JLabel("DECASPORT");
			l.setFont(TITULO);
			l.setForeground(AZUL);
			return l;
		}
		// La imagen original tiene mucho margen blanco: nos quedamos con la zona del logo.
		int w = imagen.getWidth(), h = imagen.getHeight();
		BufferedImage recorte = imagen.getSubimage(w * 21 / 100, h * 22 / 100, w * 58 / 100, h * 56 / 100);
		int alto = recorte.getHeight() * ancho / recorte.getWidth();
		Image escalada = recorte.getScaledInstance(ancho, alto, Image.SCALE_SMOOTH);
		JLabel l = new JLabel(new ImageIcon(escalada));
		l.getAccessibleContext().setAccessibleName("DecaSport, equipamiento deportivo");
		return l;
	}

	public static String euros(double valor) {
		return String.format("%,.2f €", valor);
	}
}
