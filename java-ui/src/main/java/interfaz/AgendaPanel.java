package interfaz;

import java.awt.BorderLayout;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import api.ApiClient;
import modelo.Partner;

/**
 * Agenda de visitas. Fecha y hora se eligen con selectores (no se admiten fechas pasadas),
 * y partner y comercial se eligen de listas. Las citas se guardan en memoria: la API no tiene agenda.
 */
class AgendaPanel extends JPanel {
    private record Cita(LocalDate fecha, LocalTime hora, String partner, String comercial, String notas) {}

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final ZoneId ZONA = ZoneId.systemDefault();

    private final List<Cita> citas = new ArrayList<>(List.of(
            new Cita(LocalDate.now(), LocalTime.of(10, 0), "Deportes Ane", "Iker", "Presentar catálogo")));
    private final List<Partner> partners = new ArrayList<>();
    private final DefaultTableModel modelo = UI.modelo(
            new String[]{"Fecha", "Hora", "Partner", "Comercial", "Notas"}, new Object[0][]);
    private final JTable tabla = UI.tabla(modelo);
    private final JButton actualizar = UI.boton("Actualizar partners", false);

    AgendaPanel() {
        super(new BorderLayout());
        TableRowSorter<DefaultTableModel> orden = new TableRowSorter<>(modelo);
        tabla.setRowSorter(orden);

        JTextField buscar = new JTextField(18);
        buscar.getDocument().addDocumentListener(new DocumentListener() {
            void filtrar() { orden.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(buscar.getText()))); }
            public void insertUpdate(DocumentEvent e) { filtrar(); }
            public void removeUpdate(DocumentEvent e) { filtrar(); }
            public void changedUpdate(DocumentEvent e) { filtrar(); }
        });

        JButton nuevo = UI.boton("Nuevo", true);
        JButton editar = UI.boton("Editar", false);
        JButton eliminar = UI.boton("Eliminar", false);
        actualizar.addActionListener(e -> cargarPartners());
        nuevo.addActionListener(e -> ficha(null));
        editar.addActionListener(e -> seleccionada(this::ficha));
        eliminar.addActionListener(e -> seleccionada(this::eliminar));

        add(UI.pagina("Agenda", new JScrollPane(tabla),
                new JLabel("Buscar"), buscar, actualizar, nuevo, editar, eliminar));
        pintar();
        cargarPartners();
    }

    private void seleccionada(java.util.function.Consumer<Cita> accion) {
        int f = tabla.getSelectedRow();
        if (f < 0) {
            JOptionPane.showMessageDialog(this, "Selecciona una fila.");
            return;
        }
        accion.accept(citas.get(tabla.convertRowIndexToModel(f)));
    }

    private void ficha(Cita original) {
        if (partners.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "No hay partners cargados. Pulsa «Actualizar partners» cuando haya conexión con la API.");
            return;
        }
        LocalDate hoy = LocalDate.now();

        // Selector de fecha: el modelo no deja bajar de hoy ni escribir una fecha anterior
        LocalDate inicial = original == null || original.fecha().isBefore(hoy) ? hoy : original.fecha();
        SpinnerDateModel modeloFecha = new SpinnerDateModel(aDate(inicial), aDate(hoy), null, java.util.Calendar.DAY_OF_MONTH);
        JSpinner fecha = new JSpinner(modeloFecha);
        fecha.setEditor(new JSpinner.DateEditor(fecha, "dd/MM/yyyy"));

        // Selector de hora: tramos de 15 minutos entre las 07:00 y las 21:00
        JComboBox<LocalTime> hora = new JComboBox<>();
        for (LocalTime t = LocalTime.of(7, 0); !t.isAfter(LocalTime.of(21, 0)); t = t.plusMinutes(15)) hora.addItem(t);
        if (original != null && ((DefaultComboBoxModel<LocalTime>) hora.getModel()).getIndexOf(original.hora()) < 0)
            hora.addItem(original.hora());
        hora.setSelectedItem(original == null ? LocalTime.of(9, 0) : original.hora());

        JComboBox<String> partner = new JComboBox<>(partners.stream().map(Partner::nombre).toArray(String[]::new));
        JComboBox<String> comercial = new JComboBox<>(Comerciales.nombres().toArray(String[]::new));
        JTextField notas = new JTextField(24);
        if (original != null) {
            partner.setSelectedItem(original.partner());
            comercial.setSelectedItem(original.comercial());
            notas.setText(original.notas());
        }

        int r = JOptionPane.showConfirmDialog(this,
                UI.formulario(new String[]{"Fecha", "Hora", "Partner", "Comercial", "Notas"},
                        new JComponent[]{fecha, hora, partner, comercial, notas}),
                "Agenda" + (original == null ? " - Alta" : " - Edición"),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (r != JOptionPane.OK_OPTION) return;

        LocalDate elegida = aLocalDate((Date) fecha.getValue());
        if (elegida.isBefore(hoy)) { // por si acaso: el selector ya lo impide
            JOptionPane.showMessageDialog(this, "La fecha no puede ser anterior a hoy.");
            return;
        }
        Cita nueva = new Cita(elegida, (LocalTime) hora.getSelectedItem(),
                (String) partner.getSelectedItem(), (String) comercial.getSelectedItem(), notas.getText().trim());
        if (original != null) citas.remove(original);
        citas.add(nueva);
        pintar();
    }

    private void eliminar(Cita c) {
        if (JOptionPane.showConfirmDialog(this, "¿Eliminar la cita seleccionada?", "Agenda",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        citas.remove(c);
        pintar();
    }

    /** Ordena por fecha y hora y rellena la tabla. */
    private void pintar() {
        citas.sort(Comparator.comparing(Cita::fecha).thenComparing(Cita::hora));
        modelo.setRowCount(0);
        for (Cita c : citas)
            modelo.addRow(new Object[]{c.fecha().format(FECHA), c.hora(), c.partner(), c.comercial(), c.notas()});
    }

    private void cargarPartners() {
        actualizar.setEnabled(false);
        // La llamada va en segundo plano para no bloquear la ventana
        new SwingWorker<List<Partner>, Void>() {
            @Override protected List<Partner> doInBackground() throws Exception {
                return new ApiClient().listarPartners();
            }

            @Override protected void done() {
                actualizar.setEnabled(true);
                try {
                    partners.clear();
                    partners.addAll(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    JOptionPane.showMessageDialog(AgendaPanel.this,
                            "No se pudieron cargar los partners: " + e.getCause().getMessage());
                }
            }
        }.execute();
    }

    private static Date aDate(LocalDate d) {
        return Date.from(d.atStartOfDay(ZONA).toInstant());
    }

    private static LocalDate aLocalDate(Date d) {
        return d.toInstant().atZone(ZONA).toLocalDate();
    }
}
