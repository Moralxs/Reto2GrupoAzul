package interfaz.modulos;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextArea;

import api.ApiCliente;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import interfaz.Estilo;
import interfaz.Tarea;
import modelo.Sesion;

/**
 * Exporta en JSON los cambios hechos en cada pantalla y pide a la API que lo
 * guarde y envíe el correo de aviso a la delegación.
 */
public class PanelEnviar extends PanelModulo {

	private static final long serialVersionUID = 1L;
	private static final String DESTINO = "xabiermorales03@gmail.com";
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	private final JTextArea vista = new JTextArea();
	private final JLabel contador = Estilo.texto(" ");
	private final JLabel resultado = new JLabel(" ");

	public PanelEnviar() {
		super("Enviar a delegación", "Exportación en JSON y correo de aviso", null);

		JPanel lado = Estilo.panelTarjeta(null);
		lado.setLayout(new BoxLayout(lado, BoxLayout.Y_AXIS));
		lado.setPreferredSize(new java.awt.Dimension(320, 0));
		JLabel t = new JLabel("Exportar y avisar");
		t.setFont(Estilo.SUBTITULO);
		lado.add(t);
		lado.add(Box.createVerticalStrut(8));
		lado.add(Estilo.texto("<html>Se exportan los cambios de esta sesión y se avisa por correo a:</html>"));
		JLabel correo = new JLabel(DESTINO);
		correo.setFont(Estilo.NORMAL.deriveFont(Font.BOLD));
		correo.setForeground(Estilo.AZUL);
		lado.add(correo);
		lado.add(Box.createVerticalStrut(8));
		lado.add(contador);
		lado.add(Box.createVerticalStrut(14));
		JButton enviar = Estilo.boton("Exportar y enviar correo");
		JButton guardar = Estilo.botonSecundario("Guardar copia en este equipo…");
		enviar.addActionListener(e -> enviar(enviar));
		guardar.addActionListener(e -> guardarCopia());
		lado.add(enviar);
		lado.add(Box.createVerticalStrut(8));
		lado.add(guardar);
		lado.add(Box.createVerticalStrut(12));
		resultado.setFont(Estilo.PEQUENA);
		lado.add(resultado);

		vista.setEditable(false);
		vista.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
		vista.setBackground(new Color(0x14243B));
		vista.setForeground(new Color(0xD8E4F5));
		vista.setCaretColor(Color.WHITE);
		vista.setMargin(new java.awt.Insets(12, 12, 12, 12));

		cuerpo.add(lado, BorderLayout.WEST);
		cuerpo.add(Estilo.scroll(vista), BorderLayout.CENTER);
	}

	private JsonObject datos() {
		JsonObject d = new JsonObject();
		d.addProperty("destinatario", DESTINO);
		d.addProperty("usuario", Sesion.getUsername() + " (" + Sesion.getRol() + ")");
		d.addProperty("generado", LocalDateTime.now().withNano(0).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
		d.add("cambios", Sesion.getCambios());
		return d;
	}

	@Override
	public void alMostrar() {
		vista.setText(GSON.toJson(datos()));
		vista.setCaretPosition(0);
		contador.setText(Sesion.getCambios().size() + " cambios registrados");
	}

	private void enviar(JButton boton) {
		if (Sesion.getCambios().isEmpty()) {
			JOptionPane.showMessageDialog(this, "No hay cambios que enviar.");
			return;
		}
		JsonObject datos = datos();
		boton.setEnabled(false);
		Tarea.ejecutar(this, () -> {
			try {
				return ApiCliente.enviarDelegacion(datos);
			} finally {
				javax.swing.SwingUtilities.invokeLater(() -> boton.setEnabled(true));
			}
		}, r -> {
			boolean enviado = r.has("correoEnviado") && r.get("correoEnviado").getAsBoolean();
			String archivo = txt(r, "archivo");
			if (enviado) {
				resultado.setForeground(Estilo.OK);
				resultado.setText("<html>Exportado " + archivo + " y correo enviado.</html>");
				Sesion.limpiarCambios();
				alMostrar();
			} else {
				resultado.setForeground(Estilo.ERROR);
				resultado.setText("<html>Exportado " + archivo + ", pero el correo no se envió: " + txt(r, "motivo") + "</html>");
			}
		});
	}

	private void guardarCopia() {
		JFileChooser selector = new JFileChooser();
		selector.setSelectedFile(new java.io.File("decasport_cambios.json"));
		if (selector.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
		try {
			Files.writeString(selector.getSelectedFile().toPath(), GSON.toJson(datos()), StandardCharsets.UTF_8);
			resultado.setForeground(Estilo.OK);
			resultado.setText("Copia guardada.");
		} catch (IOException e) {
			JOptionPane.showMessageDialog(this, "No se pudo guardar: " + e.getMessage());
		}
	}
}
