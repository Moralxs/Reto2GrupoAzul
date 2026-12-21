package interfaz;

import api.ApiClient;
import erp.Usuarios;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import modelo.Cita;
import modelo.Partner;
import util.Almacen;
import util.Sesion;

/**
 * Agenda de visitas a partners. Las citas se guardan en ~/.decasport/erp/agenda.json.
 * No se admiten fechas pasadas ni dos citas del mismo comercial a la misma hora.
 */
class AgendaPanel extends JPanel implements Recargable {
    static final Almacen<Cita> AGENDA = new Almacen<>("agenda", Cita.class, Cita::id);

    private final List<Cita> citas = new ArrayList<>();
    private final List<Partner> partners = new ArrayList<>();
    private final DefaultTableModel modelo = UI.modelo(
            new String[]{"Fecha", "Hora", "Partner", "Comercial", "Notas"}, new Object[0][]);
    private final JTable tabla = UI.tabla(modelo);
    private final JCheckBox pasadas = new JCheckBox("Ver pasadas");

    AgendaPanel() {
        super(new BorderLayout());
        JButton actualizar = UI.boton("Actualizar", false);
        JButton nuevo = UI.boton("Nueva visita", true);
        JButton editar = UI.boton("Editar", false);
        JButton eliminar = UI.boton("Eliminar", false);
        UI.ayuda(actualizar, "Recargar citas y partners (F5)", 'A');
        UI.ayuda(nuevo, "Programar una visita (Ctrl+N)", 'N');
        UI.ayuda(editar, "Cambiar la visita (doble clic o Enter)", 'E');
        UI.ayuda(eliminar, "Anular la visita", 'L');
        actualizar.addActionListener(e -> recargar());
        nuevo.addActionListener(e -> ficha(null));
        editar.addActionListener(e -> seleccionada(this::ficha));
        eliminar.addActionListener(e -> seleccionada(this::eliminar));
        pasadas.setOpaque(false);
        pasadas.addActionListener(e -> recargar());
        UI.alDobleClic(tabla, () -> seleccionada(this::ficha));
        UI.atajo(this, "ctrl N", () -> ficha(null));
        UI.atajo(this, "F5", this::recargar);

        JPanel centro = new JPanel(new BorderLayout(0, 8));
        centro.setOpaque(false);
        centro.add(UI.fila(FlowLayout.LEFT, new JLabel("Buscar"), UI.buscador(tabla), pasadas, actualizar), BorderLayout.NORTH);
        centro.add(new JScrollPane(tabla));
        add(UI.pagina("Agenda", centro, nuevo, editar, eliminar));
        recargar();
    }

    private void seleccionada(java.util.function.Consumer<Cita> accion) {
        int f = UI.seleccion(tabla, "Selecciona una visita.");
        if (f >= 0) accion.accept(citas.get(f));
    }

    @Override public void recargar() {
        UI.enSegundoPlano(this, "No se pudo cargar la agenda", () -> {
            List<Partner> p;
            try {
                p = new ApiClient().listarPartners();
            } catch (Exception e) {
                p = List.of();   // sin API se ven las citas, pero no se pueden crear
            }
            return new Object[]{AGENDA.todos(), p};
        }, r -> {
            @SuppressWarnings("unchecked") List<Cita> todas = (List<Cita>) r[0];
            @SuppressWarnings("unchecked") List<Partner> ps = (List<Partner>) r[1];
            partners.clear();
            partners.addAll(ps);
            String hoy = LocalDate.now().toString();
            citas.clear();
            todas.stream()
                    .filter(c -> Sesion.veTodo() || c.usuarioId() == Sesion.usuarioId())
                    .filter(c -> pasadas.isSelected() || c.fecha().compareTo(hoy) >= 0)
                    .sorted(Comparator.comparing(Cita::fecha).thenComparing(Cita::hora))
                    .forEach(citas::add);
            modelo.setRowCount(0);
            for (Cita c : citas)
                modelo.addRow(new Object[]{UI.fechaCorta(c.fecha()), c.hora(), c.partner(), Comerciales.nombre(c.usuarioId()), c.notas()});
        });
    }

    private void ficha(Cita original) {
        if (partners.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No hay partners cargados: la API no responde o no hay ninguno.");
            return;
        }
        LocalDate hoy = LocalDate.now();
        JSpinner fecha = UI.fecha(original == null ? hoy : LocalDate.parse(original.fecha()), hoy);
        // Tramos de 15 minutos entre las 07:00 y las 21:00
        JComboBox<String> hora = new JComboBox<>();
        for (LocalTime t = LocalTime.of(7, 0); !t.isAfter(LocalTime.of(21, 0)); t = t.plusMinutes(15)) hora.addItem(t.toString());
        hora.setSelectedItem(original == null ? "09:00" : original.hora());
        JComboBox<UI.Opcion<Long>> partner = UI.combo(partners.stream()
                .map(p -> new UI.Opcion<>(p.id(), p.nombre() + " (" + p.cif() + ")")).toList(), original == null ? null : original.partnerId());
        JComboBox<Usuarios.Cuenta> comercial = new JComboBox<>(Comerciales.array());
        comercial.setSelectedItem(Comerciales.porId(original == null ? Sesion.usuarioId() : original.usuarioId()));
        comercial.setEnabled(Sesion.veTodo());
        JTextField notas = new JTextField(original == null ? "" : original.notas(), 26);
        if (!UI.dialogo(this, "Agenda" + (original == null ? " - Nueva visita" : " - Edición"),
                UI.formulario(new String[]{"Fecha", "Hora", "Partner", "Comercial", "Notas"},
                        new JComponent[]{fecha, hora, partner, comercial, notas}))) return;

        LocalDate f = UI.leerFecha(fecha);
        String h = (String) hora.getSelectedItem();
        if (LocalDateTime.of(f, LocalTime.parse(h)).isBefore(LocalDateTime.now())) {
            JOptionPane.showMessageDialog(this, "La visita no puede ser en el pasado.");
            return;
        }
        long usuario = ((Usuarios.Cuenta) comercial.getSelectedItem()).id();
        Long partnerId = UI.valor(partner);
        String partnerNombre = partners.stream().filter(p -> p.id() == partnerId).map(Partner::nombre).findFirst().orElse("");
        UI.enSegundoPlano(this, "No se pudo guardar", () -> {
            boolean ocupado = AGENDA.todos().stream().anyMatch(c -> c.usuarioId() == usuario && c.fecha().equals(f.toString())
                    && c.hora().equals(h) && (original == null || c.id() != original.id()));
            if (ocupado) throw new IllegalArgumentException(Comerciales.nombre(usuario) + " ya tiene una visita ese día a esa hora.");
            Cita c = new Cita(original == null ? AGENDA.nuevoId() : original.id(), f.toString(), h, partnerId, partnerNombre,
                    usuario, notas.getText().trim());
            AGENDA.guardar(c);
            Sesion.anotar((original == null ? "Visita programada" : "Visita modificada") + " con " + partnerNombre + " el " + f + " " + h);
            return null;
        }, r -> recargar());
    }

    private void eliminar(Cita c) {
        if (!UI.confirmar(this, "¿Anular la visita a " + c.partner() + " del " + UI.fechaCorta(c.fecha()) + "?")) return;
        UI.enSegundoPlano(this, "No se pudo eliminar", () -> {
            AGENDA.eliminar(c.id());
            Sesion.anotar("Visita anulada con " + c.partner() + " el " + c.fecha());
            return null;
        }, r -> recargar());
    }
}
