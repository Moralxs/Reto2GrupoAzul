package interfaz.modulos;

import java.awt.BorderLayout;
import java.awt.FlowLayout;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

import interfaz.Estilo;

/** Base común: título, subtítulo con la colección de MongoDB y zona de contenido. */
abstract class PanelModulo extends JPanel implements Modulo {

	private static final long serialVersionUID = 1L;

	protected final JPanel cuerpo = new JPanel(new BorderLayout(16, 16));

	PanelModulo(String titulo, String subtitulo, String coleccion) {
		super(new BorderLayout(0, 18));
		setBackground(Estilo.FONDO);
		setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));

		JPanel cabecera = new JPanel();
		cabecera.setLayout(new BoxLayout(cabecera, BoxLayout.Y_AXIS));
		cabecera.setOpaque(false);
		cabecera.add(Estilo.titulo(titulo));
		JPanel linea = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 4));
		linea.setOpaque(false);
		linea.setAlignmentX(LEFT_ALIGNMENT);
		linea.add(Estilo.texto(subtitulo));
		if (coleccion != null) {
			JLabel chip = new JLabel(coleccion);
			chip.setFont(new java.awt.Font(java.awt.Font.MONOSPACED, java.awt.Font.PLAIN, 12));
			chip.setOpaque(true);
			chip.setBackground(new java.awt.Color(0xFDEBDD));
			chip.setForeground(new java.awt.Color(0x8A3D06));
			chip.setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));
			linea.add(javax.swing.Box.createHorizontalStrut(10));
			linea.add(chip);
		}
		cabecera.add(linea);
		add(cabecera, BorderLayout.NORTH);

		cuerpo.setOpaque(false);
		add(cuerpo, BorderLayout.CENTER);
	}

	@Override
	public void alMostrar() {
		// Por defecto no recarga nada.
	}

	protected static String txt(com.google.gson.JsonObject o, String campo) {
		return o.has(campo) && !o.get(campo).isJsonNull() ? o.get(campo).getAsString() : "";
	}
}
