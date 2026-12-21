package interfaz;

import erp.Usuarios;
import erp.Erp;
import java.awt.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import modelo.Oportunidad;
import util.Dinero;
import util.Sesion;

/**
 * Oportunidades: primer paso del ciclo. De aquí se crea el presupuesto y se consulta su seguimiento.
 * Se guardan en local (Erp.OPORTUNIDADES); los clientes vienen de la API.
 */
class OportunidadesPanel extends JPanel implements Recargable {
    private final DefaultTableModel modelo = UI.modelo(new String[]{
            "Nº", "Cliente", "Título", "Etapa", "Importe estimado", "Prob. %", "Ponderado", "Cierre previsto", "Comercial", "Pedido"},
            new Object[0][]);
    private final JTable tabla = UI.tabla(modelo);
    private final Kanban<Oportunidad> kanban;
    private final CardLayout vistas = new CardLayout();
    private final JPanel centroVistas = new JPanel(vistas);
    private final JToggleButton verKanban = new JToggleButton("Kanban", true);
    private final JToggleButton verLista = new JToggleButton("Lista");
    private final List<Oportunidad> registros = new ArrayList<>();
    private final JLabel resumen = new JLabel(" ");
    private final JCheckBox soloAbiertas = new JCheckBox("Solo abiertas", true);
    private Datos datos = new Datos(List.of(), List.of());
    private List<Oportunidad> todas = List.of();

    /** Los pone MainFrame para saltar a otras pantallas. */
    Consumer<Oportunidad> alPresupuestar = o -> {};
    Consumer<Oportunidad> alVerSeguimiento = o -> {};

    OportunidadesPanel() {
        super(new BorderLayout());
        JButton actualizar = UI.boton("Actualizar", false);
        JButton nuevo = UI.boton("Nueva", true);
        JButton editar = UI.boton("Editar", false);
        JButton etapa = UI.boton("Cambiar etapa", false);
        JButton presupuestar = UI.boton("Crear presupuesto", true);
        JButton seguimiento = UI.boton("Seguimiento", false);
        JButton eliminar = UI.boton("Eliminar", false);
        UI.ayuda(nuevo, "Nueva oportunidad (Ctrl+N)", 'N');
        UI.ayuda(editar, "Editar la seleccionada (doble clic o Enter)", 'E');
        UI.ayuda(etapa, "Mover a otra etapa (en Kanban también se puede arrastrar)", 'T');
        UI.ayuda(presupuestar, "Crear un presupuesto para esta oportunidad", 'P');
        UI.ayuda(seguimiento, "Ver el historial de seguimiento", 'S');
        UI.ayuda(actualizar, "Volver a cargar (F5)", 'A');
        actualizar.addActionListener(e -> recargar());
        soloAbiertas.setOpaque(false);
        soloAbiertas.addActionListener(e -> pintar());
        nuevo.addActionListener(e -> ficha(null));
        editar.addActionListener(e -> seleccionada(this::ficha));
        etapa.addActionListener(e -> seleccionada(this::cambiarEtapa));
        presupuestar.addActionListener(e -> seleccionada(o -> {
            if (!o.abierta()) JOptionPane.showMessageDialog(this, "La oportunidad está " + o.etapa() + ".");
            else alPresupuestar.accept(o);
        }));
        seguimiento.addActionListener(e -> seleccionada(alVerSeguimiento));
        eliminar.addActionListener(e -> seleccionada(this::eliminar));
        eliminar.setVisible(Sesion.puede(Usuarios.Permiso.BORRAR));

        kanban = new Kanban<>(Oportunidad.ETAPAS, Oportunidad::etapa, this::tarjeta,
                l -> l.size() + " · " + Dinero.formatear(l.stream().map(Oportunidad::importeEstimado)
                        .reduce(BigDecimal.ZERO, BigDecimal::add)));
        kanban.alAbrir = this::ficha;
        kanban.alMover = this::moverA;
        UI.alDobleClic(tabla, () -> seleccionada(this::ficha));

        // Selector de vista como el de Odoo
        ButtonGroup grupo = new ButtonGroup();
        grupo.add(verKanban);
        grupo.add(verLista);
        verKanban.addActionListener(e -> { vistas.show(centroVistas, "kanban"); pintar(); });
        verLista.addActionListener(e -> { vistas.show(centroVistas, "lista"); pintar(); });
        UI.ayuda(verKanban, "Vista por etapas: arrastra las tarjetas para cambiarlas de etapa", 'K');
        UI.ayuda(verLista, "Vista en tabla", 'I');
        centroVistas.setOpaque(false);
        JScrollPane scrollKanban = new JScrollPane(kanban);
        scrollKanban.setBorder(null);
        scrollKanban.getViewport().setOpaque(false);
        scrollKanban.setOpaque(false);
        centroVistas.add(scrollKanban, "kanban");
        centroVistas.add(new JScrollPane(tabla), "lista");

        JPanel centro = new JPanel(new BorderLayout(0, 8));
        centro.setOpaque(false);
        centro.add(UI.fila(FlowLayout.LEFT, verKanban, verLista, new JLabel("Buscar"), UI.buscador(tabla),
                soloAbiertas, actualizar), BorderLayout.NORTH);
        centro.add(centroVistas);
        centro.add(resumen, BorderLayout.SOUTH);
        add(UI.pagina("Oportunidades", centro, nuevo, editar, etapa, presupuestar, seguimiento, eliminar));
        UI.atajo(this, "ctrl N", () -> ficha(null));
        UI.atajo(this, "F5", this::recargar);
        recargar();
    }

    private String tarjeta(Oportunidad o) {
        int estrellas = o.probabilidad() >= 75 ? 3 : o.probabilidad() >= 40 ? 2 : o.probabilidad() > 0 ? 1 : 0;
        return "<b>" + esc(o.titulo()) + "</b><br>" + esc(datos.cliente(o.clienteId()))
                + "<br><span style='color:#714B67'><b>" + Dinero.formatear(o.importeEstimado()) + "</b></span>"
                + " &nbsp;<span style='color:#E8A400'>" + "★".repeat(estrellas) + "</span><span style='color:#ccc'>"
                + "★".repeat(3 - estrellas) + "</span><br><span style='color:#6b6b6b'>"
                + Comerciales.nombre(o.usuarioId()) + " · " + UI.fechaCorta(o.fechaCierrePrevista())
                + (o.ventaId() == null ? "" : " · pedido " + o.ventaId()) + "</span>";
    }

    private static String esc(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;");
    }

    private void seleccionada(Consumer<Oportunidad> accion) {
        if (verKanban.isSelected()) {
            Oportunidad o = kanban.seleccionado();
            if (o == null) JOptionPane.showMessageDialog(this, "Pulsa sobre una tarjeta para seleccionarla.");
            else accion.accept(o);
            return;
        }
        int f = UI.seleccion(tabla, "Selecciona una oportunidad.");
        if (f >= 0) accion.accept(registros.get(f));
    }

    @Override public void recargar() {
        UI.enSegundoPlano(this, "No se pudieron cargar las oportunidades",
                () -> new Object[]{Erp.OPORTUNIDADES.todos(), Datos.cargarOVacio()},
                r -> {
                    @SuppressWarnings("unchecked") List<Oportunidad> l = (List<Oportunidad>) r[0];
                    datos = (Datos) r[1];
                    // Un comercial solo ve sus oportunidades; administración las ve todas
                    todas = Sesion.veTodo() ? l : l.stream().filter(o -> o.usuarioId() == Sesion.usuarioId()).toList();
                    pintar();
                });
    }

    private void pintar() {
        registros.clear();
        todas.stream().filter(o -> !soloAbiertas.isSelected() || o.abierta()).forEach(registros::add);
        modelo.setRowCount(0);
        BigDecimal pipeline = BigDecimal.ZERO, ponderado = BigDecimal.ZERO;
        for (Oportunidad o : registros) {
            BigDecimal pond = ponderado(o);
            modelo.addRow(new Object[]{o.id(), datos.cliente(o.clienteId()), o.titulo(), o.etapa(),
                    Dinero.formatear(o.importeEstimado()), o.probabilidad(), Dinero.formatear(pond),
                    UI.fechaCorta(o.fechaCierrePrevista()), Comerciales.nombre(o.usuarioId()),
                    o.ventaId() == null ? "" : o.ventaId()});
            if (o.abierta()) {
                pipeline = pipeline.add(o.importeEstimado());
                ponderado = ponderado.add(pond);
            }
        }
        // En kanban se ven también GANADA/PERDIDA (las de los últimos 30 días) para ver el resultado
        String hace30 = LocalDate.now().minusDays(30).toString();
        kanban.pintar(todas.stream().filter(o -> o.abierta() || !soloAbiertas.isSelected()
                || (o.fechaCierrePrevista() != null && o.fechaCierrePrevista().compareTo(hace30) >= 0)).toList());
        long abiertas = todas.stream().filter(Oportunidad::abierta).count();
        long ganadas = todas.stream().filter(o -> "GANADA".equals(o.etapa())).count();
        long cerradas = todas.size() - abiertas;
        resumen.setText("Abiertas: " + abiertas + "   Cartera: " + Dinero.formatear(pipeline)
                + "   Previsión ponderada: " + Dinero.formatear(ponderado)
                + "   Tasa de éxito: " + (cerradas == 0 ? "-" : (ganadas * 100 / cerradas) + " %")
                + (datos.clientes().isEmpty() ? "   ⚠ API sin conexión: no se pueden crear oportunidades" : ""));
    }

    /** Tarjeta arrastrada en el kanban. */
    private void moverA(Oportunidad o, String etapa) {
        if ("PERDIDA".equals(etapa) && !UI.confirmar(this, "¿Marcar «" + o.titulo() + "» como PERDIDA? Ya no se podrá reabrir."))
            return;
        UI.enSegundoPlano(this, "No se pudo mover", () -> { Erp.cambiarEtapa(o, etapa); return null; }, r -> recargar());
    }

    static BigDecimal ponderado(Oportunidad o) {
        return o.importeEstimado().multiply(BigDecimal.valueOf(o.probabilidad()))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    private void ficha(Oportunidad original) {
        if (datos.clientes().isEmpty()) {
            JOptionPane.showMessageDialog(this, "No hay clientes cargados. Pulsa «Actualizar» con la API encendida.");
            return;
        }
        if (original != null && !original.abierta()) {
            JOptionPane.showMessageDialog(this, "La oportunidad está " + original.etapa() + " y ya no se edita.");
            return;
        }
        JComboBox<UI.Opcion<Long>> cliente = UI.combo(datos.opcionesClientes(), original == null ? null : original.clienteId());
        JTextField titulo = new JTextField(original == null ? "" : original.titulo(), 24);
        JComboBox<Usuarios.Cuenta> comercial = new JComboBox<>(Comerciales.array());
        comercial.setSelectedItem(Comerciales.porId(original == null ? Sesion.usuarioId() : original.usuarioId()));
        comercial.setEnabled(Sesion.veTodo());   // un comercial no reparte oportunidades a otros
        JTextField importe = new JTextField(original == null ? "0,00" : original.importeEstimado().toPlainString().replace('.', ','));
        JSpinner prob = new JSpinner(new SpinnerNumberModel(original == null ? 20 : original.probabilidad(), 0, 100, 5));
        LocalDate cierre = original == null || original.fechaCierrePrevista() == null
                ? LocalDate.now().plusMonths(1) : LocalDate.parse(original.fechaCierrePrevista());
        JSpinner fecha = UI.fecha(cierre, LocalDate.now());
        JTextArea notas = new JTextArea(original == null || original.notas() == null ? "" : original.notas(), 3, 24);
        notas.setLineWrap(true);
        cliente.setEnabled(original == null);   // el cliente no cambia: tiene presupuestos asociados

        if (!UI.dialogo(this, "Oportunidad" + (original == null ? " - Alta" : " - Edición " + original.id()),
                UI.formulario(new String[]{"Cliente", "Título", "Comercial", "Importe estimado (€)", "Probabilidad %",
                                "Cierre previsto", "Notas"},
                        new JComponent[]{cliente, titulo, comercial, importe, prob, fecha, new JScrollPane(notas)}))) return;
        BigDecimal euros;
        try {
            euros = Dinero.leer(importe.getText());
            if (euros.signum() < 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "El importe tiene que ser un número positivo, por ejemplo 1250,00.");
            return;
        }
        Oportunidad o = new Oportunidad(original == null ? 0 : original.id(), UI.valor(cliente),
                ((Usuarios.Cuenta) comercial.getSelectedItem()).id(), titulo.getText().trim(),
                original == null ? "NUEVA" : original.etapa(), euros, (Integer) prob.getValue(),
                original == null ? null : original.fechaCreacion(), UI.leerFecha(fecha).toString(),
                original == null ? null : original.ventaId(), notas.getText().trim());
        UI.enSegundoPlano(this, "No se pudo guardar", () -> Erp.guardarOportunidad(o), g -> recargar());
    }

    private void cambiarEtapa(Oportunidad o) {
        if (!o.abierta()) {
            JOptionPane.showMessageDialog(this, "La oportunidad está " + o.etapa() + " y ya no se puede cambiar.");
            return;
        }
        // GANADA no se elige a mano: se gana al convertir un presupuesto aceptado en pedido
        Object[] etapas = Oportunidad.ETAPAS.stream().filter(e -> !e.equals("GANADA") && !e.equals(o.etapa())).toArray();
        Object nueva = JOptionPane.showInputDialog(this, "Etapa actual: " + o.etapa()
                        + "\nPara ganarla, convierte un presupuesto aceptado en pedido.",
                "Oportunidad " + o.id(), JOptionPane.PLAIN_MESSAGE, null, etapas, etapas[0]);
        if (nueva == null) return;
        if ("PERDIDA".equals(nueva) && !UI.confirmar(this, "¿Marcar como PERDIDA? Ya no se podrá reabrir.")) return;
        UI.enSegundoPlano(this, "No se pudo cambiar la etapa", () -> { Erp.cambiarEtapa(o, (String) nueva); return null; },
                r -> recargar());
    }

    private void eliminar(Oportunidad o) {
        if (!UI.confirmar(this, "¿Eliminar la oportunidad " + o.id() + "?")) return;
        UI.enSegundoPlano(this, "No se pudo eliminar", () -> { Erp.eliminarOportunidad(o); return null; }, r -> recargar());
    }
}
