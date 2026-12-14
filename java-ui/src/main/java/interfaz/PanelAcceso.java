package interfaz;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagLayout;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Base de las pantallas de registro e inicio de sesión: tarjeta centrada con el logo. */
abstract class PanelAcceso extends JPanel {

	private static final long serialVersionUID = 1L;

	protected final JPanel formulario = new JPanel();
	protected final JLabel mensaje = new JLabel(" ");

	PanelAcceso(String titulo, String subtitulo) {
		super(new GridBagLayout());
		setBackground(Estilo.FONDO);

		formulario.setLayout(new BoxLayout(formulario, BoxLayout.Y_AXIS));
		formulario.setBackground(java.awt.Color.WHITE);
		formulario.setBorder(javax.swing.BorderFactory.createCompoundBorder(
				javax.swing.BorderFactory.createLineBorder(Estilo.BORDE),
				javax.swing.BorderFactory.createEmptyBorder(24, 32, 24, 32)));

		JLabel logo = Estilo.logo(300);
		logo.setAlignmentX(Component.LEFT_ALIGNMENT);
		formulario.add(logo);
		JLabel t = Estilo.titulo(titulo);
		t.setAlignmentX(Component.LEFT_ALIGNMENT);
		formulario.add(t);
		JLabel s = Estilo.texto(subtitulo);
		s.setAlignmentX(Component.LEFT_ALIGNMENT);
		formulario.add(s);
		formulario.add(Box.createVerticalStrut(12));

		mensaje.setFont(Estilo.PEQUENA);
		mensaje.setAlignmentX(Component.LEFT_ALIGNMENT);
		add(formulario);
	}

	protected void agregar(JComponent c) {
		c.setAlignmentX(Component.LEFT_ALIGNMENT);
		formulario.add(c);
		formulario.add(Box.createVerticalStrut(10));
	}

	protected void agregarBoton(JButton b) {
		b.setAlignmentX(Component.LEFT_ALIGNMENT);
		b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
		formulario.add(b);
		formulario.add(Box.createVerticalStrut(8));
	}

	protected void error(String texto) {
		mensaje.setForeground(Estilo.ERROR);
		mensaje.setText(texto);
	}

	protected void aviso(String texto) {
		mensaje.setForeground(Estilo.OK);
		mensaje.setText(texto == null || texto.isEmpty() ? " " : texto);
	}
}
