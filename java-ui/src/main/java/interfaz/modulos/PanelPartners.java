package interfaz.modulos;

import java.awt.BorderLayout;
import java.awt.FlowLayout;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.table.DefaultTableModel;

import api.ApiCliente;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import interfaz.Estilo;
import interfaz.Tarea;

/** Información de los socios (colección partners). */
public class PanelPartners extends PanelModulo {

	private static final long serialVersionUID = 1L;

	private final DefaultTableModel modelo = Estilo.modelo("id", "CIF", "Nombre");

	public PanelPartners() {
		super("Partners", "Información de los socios", "partners");
		cuerpo.add(Estilo.scroll(Estilo.tabla(modelo)), BorderLayout.CENTER);
		JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
		acciones.setOpaque(false);
		JButton recargar = Estilo.botonSecundario("Recargar");
		recargar.addActionListener(e -> alMostrar());
		acciones.add(recargar);
		cuerpo.add(acciones, BorderLayout.SOUTH);
	}

	@Override
	public void alMostrar() {
		Tarea.ejecutar(this, ApiCliente::partners, this::pintar);
	}

	private void pintar(JsonArray partners) {
		modelo.setRowCount(0);
		for (JsonElement e : partners) {
			JsonObject p = e.getAsJsonObject();
			modelo.addRow(new Object[] { p.get("id").getAsInt(), txt(p, "cif"), txt(p, "nombre") });
		}
	}
}
