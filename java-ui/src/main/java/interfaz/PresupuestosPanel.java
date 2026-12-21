package interfaz;

import erp.Erp;
import java.awt.*;
import java.io.File;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import modelo.*;
import util.Dinero;
import util.Sesion;

/**
 * Presupuestos (ofertas). Se guardan en local; al aceptar uno, «Convertir en pedido» hace el POST /ventas.
 * Estados: BORRADOR → ENVIADO → ACEPTADO → PEDIDO, o RECHAZADO / CADUCADO (que pueden volver a BORRADOR).
 */
class PresupuestosPanel extends JPanel implements Recargable {
    private final CardLayout cartas = new CardLayout();
    private final DefaultTableModel modelo = UI.modelo(new String[]{
            "Número", "Fecha", "Cliente", "Oportunidad", "Base", "Total", "Válido hasta", "Estado", "Pedido"}, new Object[0][]);
    private final JTable tabla = UI.tabla(modelo);
    private final List<Presupuesto> registros = new ArrayList<>();
    private List<Oportunidad> oportunidades = List.of();
    private Datos datos = new Datos(List.of(), List.of());

    /** Los pone MainFrame. */
    Consumer<Long> alVerSeguimiento = id -> {};
    Runnable alCrearPedido = () -> {};

    // Ficha
    private final JLabel tituloFicha = new JLabel();
    private final JComboBox<UI.Opcion<Long>> cliente = new JComboBox<>();
    private final JLabel oportunidad = new JLabel();
    private final JComboBox<Comerciales.Comercial> comercial = new JComboBox<>(Comerciales.array());
    private final JTextField delegacion = new JTextField();
    private JSpinner validoHasta = UI.fecha(LocalDate.now(), LocalDate.now());
    private final JPanel huecoFecha = new JPanel(new BorderLayout());
    private final JTextArea observaciones = new JTextArea(2, 30);
    private final LineasEditor lineas = new LineasEditor(false);
    private final JButton guardar = UI.boton("Guardar", true);
    private Presupuesto editando;

    PresupuestosPanel() {
        setLayout(cartas);
        JButton actualizar = UI.boton("Actualizar", false);
        JButton nuevo = UI.boton("Nuevo", true);
        JButton abrir = UI.boton("Abrir", false);
        JButton estado = UI.boton("Cambiar estado", false);
        JButton pedido = UI.boton("Convertir en pedido", true);
        JButton html = UI.boton("Exportar HTML", false);
        JButton seguimiento = UI.boton("Seguimiento", false);
        JButton eliminar = UI.boton("Eliminar", false);
        actualizar.addActionListener(e -> recargar());
        nuevo.addActionListener(e -> nuevoDesde(null));
        abrir.addActionListener(e -> seleccionado(this::abrir));
        estado.addActionListener(e -> seleccionado(this::cambiarEstado));
        pedido.addActionListener(e -> seleccionado(this::convertir));
        html.addActionListener(e -> seleccionado(this::exportar));
        seguimiento.addActionListener(e -> seleccionado(p -> alVerSeguimiento.accept(p.oportunidadId())));
        eliminar.addActionListener(e -> seleccionado(this::eliminar));

        JPanel centro = new JPanel(new BorderLayout(0, 8));
        centro.setOpaque(false);
        centro.add(UI.fila(FlowLayout.LEFT, new JLabel("Buscar"), UI.buscador(tabla), actualizar, html, seguimiento, eliminar),
                BorderLayout.NORTH);
        centro.add(new JScrollPane(tabla));
        add(UI.pagina("Presupuestos", centro, nuevo, abrir, estado, pedido), "lista");
        add(ficha(), "ficha");
        recargar();
    }

    private void seleccionado(Consumer<Presupuesto> accion) {
        int f = UI.seleccion(tabla, "Selecciona un presupuesto.");
        if (f >= 0) accion.accept(registros.get(f));
    }

    @Override public void recargar() {
        UI.enSegundoPlano(this, "No se pudieron cargar los presupuestos",
                () -> new Object[]{Erp.PRESUPUESTOS.todos(), Erp.OPORTUNIDADES.todos(), Datos.cargar()},
                this::pintar);
    }

    @SuppressWarnings("unchecked")
    private void pintar(Object[] r) {
        registros.clear();
        registros.addAll((List<Presupuesto>) r[0]);
        registros.sort((a, b) -> Long.compare(b.id(), a.id()));
        oportunidades = (List<Oportunidad>) r[1];
        datos = (Datos) r[2];
        modelo.setRowCount(0);
        for (Presupuesto p : registros) {
            String estado = p.estado() + (Erp.caducado(p) && List.of("BORRADOR", "ENVIADO").contains(p.estado()) ? " (caducado)" : "");
            modelo.addRow(new Object[]{p.numero(), UI.fechaCorta(p.fecha()), datos.cliente(p.clienteId()),
                    tituloOportunidad(p.oportunidadId()), Dinero.formatear(p.baseImponible()), Dinero.formatear(p.total()),
                    UI.fechaCorta(p.validoHasta()), estado, p.ventaId() == null ? "" : p.ventaId()});
        }
    }

    private String tituloOportunidad(Long id) {
        if (id == null) return "";
        return oportunidades.stream().filter(o -> o.id() == id).map(o -> o.id() + " · " + o.titulo())
                .findFirst().orElse(String.valueOf(id));
    }

    // ---------- Acciones ----------

    /** Abre la ficha de un presupuesto nuevo; si viene de una oportunidad, hereda cliente y comercial. */
    void nuevoDesde(Oportunidad o) {
        // Se recargan los datos por si se acaba de crear la oportunidad o un cliente
        UI.enSegundoPlano(this, "No se pudieron cargar los datos", Datos::cargar, d -> {
            datos = d;
            if (d.clientes().isEmpty()) {
                JOptionPane.showMessageDialog(this, "No hay clientes en la API.");
                return;
            }
            Presupuesto p = Erp.nuevoPresupuesto(o, d.clientes().get(0).id(),
                    Comerciales.porId(o == null ? Sesion.usuarioId() : o.usuarioId()).delegacion());
            mostrarFicha(p, o == null ? "" : o.id() + " · " + o.titulo());
        });
    }

    private void abrir(Presupuesto p) {
        mostrarFicha(p, tituloOportunidad(p.oportunidadId()));
    }

    private void cambiarEstado(Presupuesto p) {
        List<String> siguientes = Erp.siguientesEstados(p);
        if (siguientes.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Un presupuesto " + p.estado() + " ya no cambia de estado."
                    + ("ACEPTADO".equals(p.estado()) ? "\nUsa «Convertir en pedido»." : ""));
            return;
        }
        Object nuevo = JOptionPane.showInputDialog(this, "Estado actual: " + p.estado(), "Presupuesto " + p.numero(),
                JOptionPane.PLAIN_MESSAGE, null, siguientes.toArray(), siguientes.get(0));
        if (nuevo == null) return;
        UI.enSegundoPlano(this, "No se pudo cambiar el estado", () -> { Erp.cambiarEstado(p, (String) nuevo); return null; },
                r -> recargar());
    }

    private void convertir(Presupuesto p) {
        if (!"ACEPTADO".equals(p.estado())) {
            JOptionPane.showMessageDialog(this, "Solo se convierten en pedido los presupuestos ACEPTADOS (este está "
                    + p.estado() + ").");
            return;
        }
        // Si el precio del catálogo ha cambiado, la API hará el pedido con el precio nuevo: se avisa
        var actuales = datos.productosPorId();
        List<String> cambios = p.lineas().stream()
                .filter(l -> actuales.containsKey(l.productoId())
                        && actuales.get(l.productoId()).precioVenta().compareTo(l.precioUnitario()) != 0)
                .map(l -> l.sku() + ": " + Dinero.formatear(l.precioUnitario()) + " → "
                        + Dinero.formatear(actuales.get(l.productoId()).precioVenta()))
                .toList();
        String aviso = cambios.isEmpty() ? "" : "\n\nOJO: han cambiado precios del catálogo y el pedido irá con los nuevos:\n"
                + String.join("\n", cambios);
        if (!UI.confirmar(this, "¿Crear el pedido del presupuesto " + p.numero() + " por " + Dinero.formatear(p.total())
                + "?\nSe enviará a la API y se descontará el stock." + aviso)) return;
        UI.enSegundoPlano(this, "No se pudo crear el pedido", () -> Erp.convertirEnPedido(p), v -> {
            JOptionPane.showMessageDialog(this, "Pedido nº " + v.id() + " creado por " + Dinero.formatear(v.total())
                    + ".\nLa oportunidad queda GANADA.");
            recargar();
            alCrearPedido.run();
        });
    }

    private void eliminar(Presupuesto p) {
        if (!"BORRADOR".equals(p.estado())) {
            JOptionPane.showMessageDialog(this, "Solo se borran borradores. Un presupuesto enviado se marca como RECHAZADO.");
            return;
        }
        if (!UI.confirmar(this, "¿Eliminar el presupuesto " + p.numero() + "?")) return;
        UI.enSegundoPlano(this, "No se pudo eliminar", () -> {
            Erp.PRESUPUESTOS.eliminar(p.id());
            Sesion.anotar("Baja del presupuesto " + p.numero());
            return null;
        }, r -> recargar());
    }

    private void exportar(Presupuesto p) {
        JFileChooser selector = new JFileChooser();
        selector.setSelectedFile(new File("presupuesto-" + p.numero() + ".html"));
        if (selector.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Cliente c = datos.clientesPorId().get(p.clienteId());
        UI.enSegundoPlano(this, "No se pudo exportar", () -> {
            Files.writeString(selector.getSelectedFile().toPath(), html(p, c));
            Sesion.anotar("Presupuesto " + p.numero() + " exportado a HTML");
            return null;
        }, r -> JOptionPane.showMessageDialog(this, "Presupuesto exportado."));
    }

    static String html(Presupuesto p, Cliente c) {
        StringBuilder h = new StringBuilder("""
                <!DOCTYPE html>
                <html lang="es"><head><meta charset="UTF-8"><title>Presupuesto %s</title>
                <style>body{font-family:sans-serif;max-width:800px;margin:auto;color:#222}
                h1{color:#714B67}table{border-collapse:collapse;width:100%%}
                td,th{border-bottom:1px solid #ddd;padding:6px 10px;text-align:left}
                .n{text-align:right}tfoot td{font-weight:bold}</style></head><body>
                <h1>Decasport · Presupuesto %s</h1>
                <p>Fecha: %s · Válido hasta: %s · Comercial: %s · Delegación: %s</p>
                """.formatted(p.numero(), p.numero(), UI.fechaCorta(p.fecha()), UI.fechaCorta(p.validoHasta()),
                esc(Comerciales.nombre(p.usuarioId())), esc(p.delegacion())));
        if (c != null)
            h.append("<p><b>").append(esc(c.razonSocial())).append("</b> · NIF ").append(esc(c.nif()))
                    .append("<br>").append(esc(c.direccion())).append("</p>\n");
        h.append("<table><thead><tr><th>Código</th><th>Producto</th><th class=n>Cantidad</th><th class=n>Precio</th>"
                + "<th class=n>Subtotal</th></tr></thead><tbody>\n");
        for (LineaPresupuesto l : p.lineas())
            h.append("<tr><td>").append(esc(l.sku())).append("</td><td>").append(esc(l.nombre()))
                    .append("</td><td class=n>").append(l.cantidad()).append("</td><td class=n>")
                    .append(Dinero.formatear(l.precioUnitario())).append("</td><td class=n>")
                    .append(Dinero.formatear(l.subtotal())).append("</td></tr>\n");
        h.append("</tbody><tfoot><tr><td colspan=4 class=n>Base imponible</td><td class=n>")
                .append(Dinero.formatear(p.baseImponible())).append("</td></tr><tr><td colspan=4 class=n>Total (IVA 21 %)</td><td class=n>")
                .append(Dinero.formatear(p.total())).append("</td></tr></tfoot></table>\n");
        if (p.observaciones() != null && !p.observaciones().isBlank())
            h.append("<p>").append(esc(p.observaciones())).append("</p>\n");
        return h.append("</body></html>\n").toString();
    }

    private static String esc(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    // ---------- Ficha ----------

    private JPanel ficha() {
        observaciones.setLineWrap(true);
        huecoFecha.setOpaque(false);
        JPanel cabecera = UI.formulario(
                new String[]{"Cliente", "Oportunidad", "Comercial", "Delegación", "Válido hasta", "Observaciones"},
                new JComponent[]{cliente, oportunidad, comercial, delegacion, huecoFecha, new JScrollPane(observaciones)});
        JButton volver = UI.boton("Volver", false);
        volver.addActionListener(e -> cartas.show(this, "lista"));
        guardar.addActionListener(e -> guardar());
        JPanel cuerpo = new JPanel(new BorderLayout(0, 8));
        cuerpo.setOpaque(false);
        cuerpo.add(cabecera, BorderLayout.NORTH);
        cuerpo.add(lineas);
        return UI.pagina(tituloFicha, cuerpo, volver, guardar);
    }

    private void mostrarFicha(Presupuesto p, String textoOportunidad) {
        editando = p;
        boolean editable = "BORRADOR".equals(p.estado());
        tituloFicha.setText(p.id() == 0 ? "Nuevo presupuesto" : "Presupuesto " + p.numero() + " · " + p.estado());
        cliente.removeAllItems();
        datos.opcionesClientes().forEach(cliente::addItem);
        for (int i = 0; i < cliente.getItemCount(); i++)
            if (cliente.getItemAt(i).valor() == p.clienteId()) cliente.setSelectedIndex(i);
        oportunidad.setText(textoOportunidad.isEmpty() ? "(sin oportunidad)" : textoOportunidad);
        comercial.setSelectedItem(Comerciales.porId(p.usuarioId()));
        delegacion.setText(p.delegacion() == null ? "" : p.delegacion());
        LocalDate validez = p.validoHasta() == null ? LocalDate.now().plusDays(Erp.VALIDEZ_DIAS) : LocalDate.parse(p.validoHasta());
        // Al editar un borrador caducado se propone una validez nueva desde hoy
        validoHasta = UI.fecha(validez.isBefore(LocalDate.now()) ? LocalDate.now().plusDays(Erp.VALIDEZ_DIAS) : validez,
                editable ? LocalDate.now() : null);
        if (!editable) validoHasta.setValue(java.util.Date.from(validez.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant()));
        huecoFecha.removeAll();
        huecoFecha.add(validoHasta);
        observaciones.setText(p.observaciones() == null ? "" : p.observaciones());
        lineas.setProductos(datos.productos());
        lineas.setLineas(p.lineas());

        cliente.setEnabled(editable && p.oportunidadId() == null);   // el de la oportunidad no se cambia
        comercial.setEnabled(editable);
        delegacion.setEnabled(editable);
        validoHasta.setEnabled(editable);
        observaciones.setEnabled(editable);
        lineas.setEditable(editable);
        guardar.setVisible(editable);
        cartas.show(this, "ficha");
    }

    private void guardar() {
        Presupuesto p = editando;
        Long clienteId = UI.valor(cliente);
        Presupuesto nuevo = new Presupuesto(p.id(), p.oportunidadId(), clienteId == null ? p.clienteId() : clienteId,
                ((Comerciales.Comercial) comercial.getSelectedItem()).id(), p.fecha(), UI.leerFecha(validoHasta).toString(),
                p.estado(), lineas.getLineas(), delegacion.getText().trim(), observaciones.getText().trim(), p.ventaId());
        guardar.setEnabled(false);
        UI.enSegundoPlano(this, "No se pudo guardar", () -> Erp.guardarPresupuesto(nuevo), g -> {
            cartas.show(this, "lista");
            recargar();
        }, () -> guardar.setEnabled(true));
    }
}
