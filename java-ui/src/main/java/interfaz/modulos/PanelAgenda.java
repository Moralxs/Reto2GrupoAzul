package interfaz.modulos;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;
import javax.swing.table.DefaultTableModel;

import api.ApiCliente;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import interfaz.Estilo;
import interfaz.Tarea;
import modelo.Sesion;

/** Agendar reuniones con socios (colección reuniones, creada por la API). */
public class PanelAgenda extends PanelModulo {

	private static final long serialVersionUID = 1L;
	private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

	private final JComboBox<Partner> partner = new JComboBox<>();
	private final JSpinner fecha = new JSpinner(new SpinnerDateModel(new Date(), null, null, Calendar.MINUTE));
	private final JTextField asunto = new JTextField();
	private final DefaultTableModel modelo = Estilo.modelo("Fecha", "Partner", "Asunto");
	private final Map<Integer, String> nombres = new HashMap<>();

	public PanelAgenda() {
		super("Agenda", "Agendar reuniones con socios", "reuniones");
		fecha.setEditor(new JSpinner.DateEditor(fecha, "dd/MM/yyyy HH:mm"));

		JPanel form = Estilo.panelTarjeta(null);
		form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
		form.setPreferredSize(new Dimension(300, 0));
		form.add(Estilo.campo("Partner", partner));
		form.add(Box.createVerticalStrut(10));
		form.add(Estilo.campo("Fecha y hora", fecha));
		form.add(Box.createVerticalStrut(10));
		form.add(Estilo.campo("Asunto", asunto));
		form.add(Box.createVerticalStrut(14));
		JButton agendar = Estilo.boton("Agendar reunión");
		agendar.setAlignmentX(LEFT_ALIGNMENT);
		agendar.addActionListener(e -> agendar());
		form.add(agendar);

		cuerpo.add(form, BorderLayout.WEST);
		cuerpo.add(Estilo.scroll(Estilo.tabla(modelo)), BorderLayout.CENTER);
	}

	@Override
	public void alMostrar() {
		Tarea.ejecutar(this, () -> new JsonArray[] { ApiCliente.partners(), ApiCliente.reuniones() }, r -> {
			partner.removeAllItems();
			nombres.clear();
			for (JsonElement e : r[0]) {
				JsonObject p = e.getAsJsonObject();
				Partner item = new Partner(p.get("id").getAsInt(), txt(p, "nombre"));
				nombres.put(item.id, item.nombre);
				partner.addItem(item);
			}
			pintar(r[1]);
		});
	}

	private void pintar(JsonArray reuniones) {
		modelo.setRowCount(0);
		for (JsonElement e : reuniones) {
			JsonObject r = e.getAsJsonObject();
			LocalDateTime cuando = OffsetDateTime.parse(txt(r, "fecha")).atZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
			int id = r.get("partner_id").getAsInt();
			modelo.addRow(new Object[] { cuando.format(FORMATO), nombres.getOrDefault(id, "Partner " + id), txt(r, "asunto") });
		}
	}

	private void agendar() {
		Partner p = (Partner) partner.getSelectedItem();
		if (p == null || asunto.getText().isBlank()) {
			JOptionPane.showMessageDialog(this, "Elige un partner y escribe el asunto.");
			return;
		}
		Date d = (Date) fecha.getValue();
		JsonObject reunion = new JsonObject();
		reunion.addProperty("partner_id", p.id);
		reunion.addProperty("usuario_id", Sesion.getUsuarioId());
		reunion.addProperty("fecha", d.toInstant().toString());
		reunion.addProperty("asunto", asunto.getText().trim());
		Tarea.ejecutar(this, () -> ApiCliente.crearReunion(reunion), creada -> {
			Sesion.registrar("Agenda", "reuniones", "insertOne", creada);
			asunto.setText("");
			alMostrar();
		});
	}

	private record Partner(int id, String nombre) {
		@Override
		public String toString() {
			return nombre;
		}
	}
}
