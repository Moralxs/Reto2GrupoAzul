package interfaz;

import erp.Erp;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import modelo.Oportunidad;
import modelo.Presupuesto;
import modelo.Seguimiento;
import util.Sesion;

/**
 * Seguimiento comercial: historial de llamadas, emails, visitas... de cada oportunidad y presupuesto,
 * con recordatorio de la próxima acción. Los cambios de estado se apuntan solos (tipo SISTEMA).
 */
class SeguimientoPanel extends JPanel implements Recargable {
    private final DefaultTableModel modelo = UI.modelo(new String[]{
            "Fecha", "Tipo", "Oportunidad", "Presupuesto", "Descripción", "Próxima acción", "Para el", "Estado", "Usuario"},
            new Object[0][]);
    private final JTable tabla = UI.tabla(modelo);
    private final List<Seguimiento> registros = new ArrayList<>();
    private final JComboBox<UI.Opcion<Long>> filtro = new JComboBox<>();
    private final JCheckBox soloPendientes = new JCheckBox("Solo pendientes");
    private final JCheckBox ocultarSistema = new JCheckBox("Ocultar automáticos");
    private final JLabel avisos = new JLabel(" ");
    private List<Seguimiento> todos = List.of();
    private List<Oportunidad> oportunidades = List.of();
    private List<Presupuesto> presupuestos = List.of();
    private Long filtrarPor;
    private boolean pintando;

    SeguimientoPanel() {
        super(new BorderLayout());
        JButton actualizar = UI.boton("Actualizar", false);
        JButton nuevo = UI.boton("Nueva acción", true);
        JButton hecha = UI.boton("Marcar hecha", false);
        UI.ayuda(nuevo, "Apuntar una llamada, email, visita… (Ctrl+N)", 'N');
        UI.ayuda(hecha, "Dar por hecha la acción seleccionada", 'H');
        UI.ayuda(actualizar, "Volver a cargar (F5)", 'A');
        UI.atajo(this, "ctrl N", this::nueva);
        UI.atajo(this, "F5", this::recargar);
        actualizar.addActionListener(e -> recargar());
        nuevo.addActionListener(e -> nueva());
        hecha.addActionListener(e -> {
            int f = UI.seleccion(tabla, "Selecciona una acción.");
            if (f >= 0) marcarHecha(registros.get(f));
        });
        for (JCheckBox c : new JCheckBox[]{soloPendientes, ocultarSistema}) {
            c.setOpaque(false);
            c.addActionListener(e -> pintar());
        }
        filtro.addActionListener(e -> {
            if (pintando) return;
            filtrarPor = UI.valor(filtro);
            pintar();
        });
        avisos.setForeground(new Color(0xB00020));

        JPanel centro = new JPanel(new BorderLayout(0, 8));
        centro.setOpaque(false);
        centro.add(UI.fila(FlowLayout.LEFT, new JLabel("Oportunidad"), filtro, soloPendientes, ocultarSistema,
                new JLabel("Buscar"), UI.buscador(tabla), actualizar), BorderLayout.NORTH);
        centro.add(new JScrollPane(tabla));
        centro.add(avisos, BorderLayout.SOUTH);
        add(UI.pagina("Seguimiento", centro, nuevo, hecha));
        recargar();
    }

    /** Desde Oportunidades/Presupuestos: muestra solo el historial de esa oportunidad (null = todas). */
    void filtrar(Long oportunidadId) {
        filtrarPor = oportunidadId;
        recargar();
    }

    @Override public void recargar() {
        UI.enSegundoPlano(this, "No se pudo cargar el seguimiento",
                () -> new Object[]{Erp.SEGUIMIENTO.todos(), Erp.OPORTUNIDADES.todos(), Erp.PRESUPUESTOS.todos()},
                this::cargar);
    }

    @SuppressWarnings("unchecked")
    private void cargar(Object[] r) {
        oportunidades = (List<Oportunidad>) r[1];
        presupuestos = (List<Presupuesto>) r[2];
        todos = (List<Seguimiento>) r[0];
        if (!Sesion.veTodo()) {
            // Un comercial ve el seguimiento de sus oportunidades y lo que ha apuntado él
            oportunidades = oportunidades.stream().filter(o -> o.usuarioId() == Sesion.usuarioId()).toList();
            var mias = oportunidades.stream().map(Oportunidad::id).toList();
            todos = todos.stream().filter(s -> mias.contains(s.oportunidadId()) || Sesion.usuario().equals(s.usuario())).toList();
        }
        pintando = true;
        filtro.removeAllItems();
        filtro.addItem(new UI.Opcion<>(null, "Todas"));
        for (Oportunidad o : oportunidades) {
            UI.Opcion<Long> op = new UI.Opcion<>(o.id(), o.id() + " · " + o.titulo());
            filtro.addItem(op);
            if (Long.valueOf(o.id()).equals(filtrarPor)) filtro.setSelectedItem(op);
        }
        pintando = false;
        pintar();
    }

    private void pintar() {
        String hoy = Erp.hoy();
        registros.clear();
        todos.stream()
                .filter(s -> filtrarPor == null || filtrarPor.equals(s.oportunidadId()))
                .filter(s -> !soloPendientes.isSelected() || !s.hecha())
                .filter(s -> !ocultarSistema.isSelected() || !"SISTEMA".equals(s.tipo()))
                .sorted((a, b) -> b.fecha().compareTo(a.fecha()))
                .forEach(registros::add);
        modelo.setRowCount(0);
        for (Seguimiento s : registros) {
            String estado = s.hecha() ? "Hecha"
                    : s.fechaProxima() != null && s.fechaProxima().compareTo(hoy) < 0 ? "Vencida"
                    : s.fechaProxima() != null && s.fechaProxima().equals(hoy) ? "Hoy" : "Pendiente";
            modelo.addRow(new Object[]{s.fecha(), s.tipo(), titulo(s.oportunidadId()),
                    s.presupuestoId() == null ? "" : "P-" + s.presupuestoId(), s.descripcion(),
                    s.proximaAccion() == null ? "" : s.proximaAccion(), UI.fechaCorta(s.fechaProxima()), estado, s.usuario()});
        }
        long pendientes = todos.stream().filter(s -> !s.hecha() && s.fechaProxima() != null
                && s.fechaProxima().compareTo(hoy) <= 0).count();
        avisos.setText(pendientes == 0 ? " " : "Tienes " + pendientes + " acción(es) para hoy o vencidas.");
    }

    private String titulo(Long id) {
        if (id == null) return "";
        return oportunidades.stream().filter(o -> o.id() == id).map(o -> o.id() + " · " + o.titulo())
                .findFirst().orElse(String.valueOf(id));
    }

    private void nueva() {
        if (oportunidades.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Primero crea una oportunidad: el seguimiento va siempre ligado a una.");
            return;
        }
        JComboBox<UI.Opcion<Long>> oportunidad = UI.combo(
                oportunidades.stream().map(o -> new UI.Opcion<>(o.id(), o.id() + " · " + o.titulo())).toList(), filtrarPor);
        JComboBox<UI.Opcion<Long>> presupuesto = new JComboBox<>();
        Consumer<Long> rellenar = id -> {
            presupuesto.removeAllItems();
            presupuesto.addItem(new UI.Opcion<>(null, "(ninguno)"));
            presupuestos.stream().filter(p -> id != null && id.equals(p.oportunidadId()))
                    .forEach(p -> presupuesto.addItem(new UI.Opcion<>(p.id(), p.numero() + " · " + p.estado())));
        };
        rellenar.accept(UI.valor(oportunidad));
        oportunidad.addActionListener(e -> rellenar.accept(UI.valor(oportunidad)));
        JComboBox<String> tipo = new JComboBox<>(Seguimiento.TIPOS.stream().filter(t -> !"SISTEMA".equals(t)).toArray(String[]::new));
        JTextArea descripcion = new JTextArea(3, 26);
        descripcion.setLineWrap(true);
        JTextField proxima = new JTextField(26);
        JCheckBox conFecha = new JCheckBox("Programar recordatorio", true);
        JSpinner fecha = UI.fecha(LocalDate.now().plusDays(3), LocalDate.now());
        conFecha.addActionListener(e -> fecha.setEnabled(conFecha.isSelected()));

        if (!UI.dialogo(this, "Nueva acción de seguimiento", UI.formulario(
                new String[]{"Oportunidad", "Presupuesto", "Tipo", "Qué se ha hecho", "Próxima acción", "", "Fecha próxima"},
                new JComponent[]{oportunidad, presupuesto, tipo, new JScrollPane(descripcion), proxima, conFecha, fecha})))
            return;
        boolean recordatorio = conFecha.isSelected() && !proxima.getText().isBlank();
        Seguimiento s = new Seguimiento(0, UI.valor(oportunidad), UI.valor(presupuesto), Erp.ahora(),
                (String) tipo.getSelectedItem(), descripcion.getText().trim(),
                proxima.getText().isBlank() ? null : proxima.getText().trim(),
                recordatorio ? UI.leerFecha(fecha).toString() : null, !recordatorio, Sesion.usuario());
        UI.enSegundoPlano(this, "No se pudo guardar", () -> Erp.guardarSeguimiento(s), g -> recargar());
    }

    private void marcarHecha(Seguimiento s) {
        if (s.hecha()) {
            JOptionPane.showMessageDialog(this, "Esa acción ya está hecha.");
            return;
        }
        UI.enSegundoPlano(this, "No se pudo guardar", () -> {
            Erp.SEGUIMIENTO.guardar(s.marcarHecha());
            Sesion.anotar("Seguimiento " + s.id() + " marcado como hecho");
            return null;
        }, r -> recargar());
    }
}
