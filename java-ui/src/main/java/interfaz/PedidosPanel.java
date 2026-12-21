package interfaz;

import api.ApiClient;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import modelo.LineaPresupuesto;
import modelo.Producto;
import modelo.Venta;
import util.Dinero;
import util.Sesion;

/**
 * Pedidos de venta: es la única pantalla que crea datos en la API (POST /ventas).
 * La API descuenta el stock, apunta la salida en el inventario y calcula base, IVA y total.
 */
class PedidosPanel extends JPanel implements Recargable {
    private final CardLayout cartas = new CardLayout();
    private final DefaultTableModel modeloVentas = UI.modelo(
            new String[]{"Nº", "Fecha", "Cliente", "Comercial", "Delegación", "Total", "Estado", "Envío", "Pago"},
            new Object[0][]);
    private final JTable listaVentas = UI.tabla(modeloVentas);
    private final List<Venta> ventas = new ArrayList<>();
    private Datos datos = new Datos(List.of(), List.of());
    private final JButton[] botones;

    // Ficha
    private final JLabel tituloFicha = new JLabel();
    private final JComboBox<UI.Opcion<Long>> cliente = new JComboBox<>();
    private final JComboBox<Comerciales.Comercial> comercial = new JComboBox<>(Comerciales.array());
    private final JTextField delegacion = new JTextField("Bizkaia");
    private final JTextField fechaEnvio = new JTextField();
    private final JTextField fechaPago = new JTextField();
    private final LineasEditor lineas = new LineasEditor(true);
    private final JButton confirmar = UI.boton("Confirmar pedido", true);
    private final JButton guardarFechas = UI.boton("Guardar fechas", true);
    /** null = pedido nuevo; si no, el pedido que se está viendo. */
    private Venta abierta;

    PedidosPanel() {
        setLayout(cartas);
        JButton actualizar = UI.boton("Actualizar", false);
        JButton nuevo = UI.boton("Nuevo pedido", true);
        JButton abrir = UI.boton("Abrir", false);
        JButton estado = UI.boton("Cambiar estado", false);
        JButton eliminar = UI.boton("Eliminar", false);
        botones = new JButton[]{actualizar, nuevo, abrir, estado, eliminar};
        actualizar.addActionListener(e -> recargar());
        nuevo.addActionListener(e -> mostrarFicha(null));
        abrir.addActionListener(e -> seleccionada(this::mostrarFicha));
        estado.addActionListener(e -> seleccionada(this::cambiarEstado));
        eliminar.addActionListener(e -> seleccionada(this::eliminar));
        JPanel centro = new JPanel(new BorderLayout(0, 8));
        centro.setOpaque(false);
        centro.add(UI.fila(FlowLayout.LEFT, new JLabel("Buscar"), UI.buscador(listaVentas), actualizar, eliminar),
                BorderLayout.NORTH);
        centro.add(new JScrollPane(listaVentas));
        add(UI.pagina("Pedidos", centro, nuevo, abrir, estado), "lista");
        add(ficha(), "ficha");
        recargar();
    }

    private void seleccionada(java.util.function.Consumer<Venta> accion) {
        int f = UI.seleccion(listaVentas, "Selecciona un pedido.");
        if (f >= 0) accion.accept(ventas.get(f));
    }

    private void cambiarEstado(Venta v) {
        if (v.cerrada()) {
            JOptionPane.showMessageDialog(this, "El pedido " + v.id() + " está " + v.estado() + " y ya no se puede cambiar.");
            return;
        }
        // Solo se ofrecen los estados a los que la API deja pasar
        List<String> opciones = Venta.ESTADOS.stream().filter(e -> !e.equals(v.estado())).toList();
        Object nuevo = JOptionPane.showInputDialog(this,
                "Estado actual: " + v.estado() + "\nAl ANULAR, el stock vuelve al almacén.",
                "Pedido " + v.id(), JOptionPane.PLAIN_MESSAGE, null, opciones.toArray(), opciones.get(0));
        if (nuevo == null) return;
        if ("ANULADA".equals(nuevo) && !UI.confirmar(this, "¿Anular el pedido " + v.id() + "? No se puede deshacer."))
            return;
        escribir("No se pudo cambiar el estado", () -> {
            new ApiClient().cambiarEstadoVenta(v.id(), (String) nuevo);
            Sesion.anotar("Pedido " + v.id() + " pasa a " + nuevo);
            return null;
        });
    }

    private void eliminar(Venta v) {
        if (!v.cerrada()) {
            JOptionPane.showMessageDialog(this, "El pedido está " + v.estado() + ": anúlalo antes de eliminarlo.");
            return;
        }
        if (!UI.confirmar(this, "¿Eliminar el pedido " + v.id() + "?")) return;
        escribir("No se pudo eliminar", () -> {
            new ApiClient().eliminarVenta(v.id());
            Sesion.anotar("Baja del pedido " + v.id());
            return null;
        });
    }

    private void escribir(String error, UI.Tarea<?> operacion) {
        activar(false);
        UI.enSegundoPlano(this, error, operacion, r -> recargar(), () -> activar(true));
    }

    @Override public void recargar() {
        activar(false);
        UI.enSegundoPlano(this, "No se pudieron cargar los pedidos",
                () -> new Object[]{new ApiClient().listarVentas(), Datos.cargar()},
                r -> pintar(r), () -> activar(true));
    }

    @SuppressWarnings("unchecked")
    private void pintar(Object[] r) {
        datos = (Datos) r[1];
        ventas.clear();
        ventas.addAll((List<Venta>) r[0]);
        ventas.sort((a, b) -> Long.compare(b.id(), a.id()));
        modeloVentas.setRowCount(0);
        for (Venta v : ventas)
            modeloVentas.addRow(new Object[]{v.id(), UI.fechaCorta(v.fecha()), datos.cliente(v.clienteId()),
                    Comerciales.nombre(v.usuarioId()), v.delegacion(), Dinero.formatear(v.total()), v.estado(),
                    UI.fechaCorta(v.fechaEnvio()), UI.fechaCorta(v.fechaPago())});
    }

    private void activar(boolean si) {
        for (JButton b : botones) b.setEnabled(si);
    }

    // ---------- Ficha ----------

    private JPanel ficha() {
        JPanel cabecera = UI.formulario(
                new String[]{"Cliente", "Comercial", "Delegación", "Fecha envío (AAAA-MM-DD)", "Fecha pago (AAAA-MM-DD)"},
                new JComponent[]{cliente, comercial, delegacion, fechaEnvio, fechaPago});
        JButton volver = UI.boton("Volver", false);
        volver.addActionListener(e -> cartas.show(this, "lista"));
        confirmar.addActionListener(e -> confirmar());
        guardarFechas.addActionListener(e -> guardarFechas());

        JPanel cuerpo = new JPanel(new BorderLayout(0, 8));
        cuerpo.setOpaque(false);
        cuerpo.add(cabecera, BorderLayout.NORTH);
        cuerpo.add(lineas);
        return UI.pagina(tituloFicha, cuerpo, volver, guardarFechas, confirmar);
    }

    private void mostrarFicha(Venta v) {
        if (datos.clientes().isEmpty()) {
            JOptionPane.showMessageDialog(this, "No hay clientes cargados. Pulsa «Actualizar» con la API encendida.");
            return;
        }
        abierta = v;
        cliente.removeAllItems();
        datos.opcionesClientes().forEach(cliente::addItem);
        lineas.setProductos(datos.productos());
        boolean nuevo = v == null;
        tituloFicha.setText(nuevo ? "Nuevo pedido" : "Pedido nº " + v.id() + " · " + v.estado());
        if (nuevo) {
            comercial.setSelectedItem(Comerciales.porId(Sesion.usuarioId()));
            delegacion.setText(Comerciales.porId(Sesion.usuarioId()).delegacion());
            fechaEnvio.setText("");
            fechaPago.setText("");
            lineas.setLineas(List.of());
        } else {
            for (int i = 0; i < cliente.getItemCount(); i++)
                if (cliente.getItemAt(i).valor() == v.clienteId()) cliente.setSelectedIndex(i);
            comercial.setSelectedItem(Comerciales.porId(v.usuarioId()));
            delegacion.setText(v.delegacion() == null ? "" : v.delegacion());
            fechaEnvio.setText(v.fechaEnvio() == null ? "" : v.fechaEnvio());
            fechaPago.setText(v.fechaPago() == null ? "" : v.fechaPago());
            Map<Long, Producto> prod = datos.productosPorId();
            lineas.setLineas(v.lineas() == null ? List.of() : v.lineas().stream().map(l -> {
                Producto p = prod.get(l.productoId());
                return new LineaPresupuesto(l.productoId(), p == null ? "?" : p.sku(),
                        p == null ? "Producto " + l.productoId() : p.nombre(), l.cantidad(), l.precioUnitario());
            }).toList());
        }
        // Cliente, comercial y líneas no se cambian una vez creado: la API solo deja tocar fechas y delegación
        cliente.setEnabled(nuevo);
        comercial.setEnabled(nuevo);
        lineas.setEditable(nuevo);
        boolean fechasEditables = nuevo || !v.cerrada() || "ENTREGADA".equals(v.estado());
        fechaEnvio.setEnabled(fechasEditables);
        fechaPago.setEnabled(fechasEditables);
        delegacion.setEnabled(fechasEditables);
        confirmar.setVisible(nuevo);
        guardarFechas.setVisible(!nuevo && fechasEditables);
        cartas.show(this, "ficha");
    }

    private void confirmar() {
        Long clienteId = UI.valor(cliente);
        List<LineaPresupuesto> ls = lineas.getLineas();
        String envio, pago;
        try {
            envio = UI.fechaOpcional(fechaEnvio.getText(), "Fecha envío");
            pago = UI.fechaOpcional(fechaPago.getText(), "Fecha pago");
        } catch (IllegalArgumentException e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
            return;
        }
        if (clienteId == null || ls.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Elige el cliente y añade al menos un producto.");
            return;
        }
        if (!UI.confirmar(this, "¿Confirmar el pedido por " + Dinero.formatear(lineas.base().multiply(
                java.math.BigDecimal.ONE.add(modelo.Presupuesto.IVA))) + " (IVA incl.)?")) return;
        long usuario = ((Comerciales.Comercial) comercial.getSelectedItem()).id();
        String deleg = delegacion.getText().trim();
        confirmar.setEnabled(false);
        UI.enSegundoPlano(this, "No se pudo crear el pedido", () -> {
            var api = new ApiClient();
            Venta v = api.crearPedido(clienteId, usuario,
                    ls.stream().map(l -> new ApiClient.LineaPedido(l.productoId(), l.cantidad())).toList(), deleg);
            // Las fechas de envío y pago no van en el POST: se guardan después con PUT
            if (envio != null || pago != null) v = api.actualizarFechasVenta(v.id(), pago, envio, null);
            Sesion.anotar("Pedido " + v.id() + " creado (" + Dinero.formatear(v.total()) + ")");
            return v;
        }, v -> {
            JOptionPane.showMessageDialog(this, "Pedido nº " + v.id() + " creado por " + Dinero.formatear(v.total()) + ".");
            cartas.show(this, "lista");
            recargar();
        }, () -> confirmar.setEnabled(true));
    }

    private void guardarFechas() {
        Venta v = abierta;
        String envio, pago;
        try {
            envio = UI.fechaOpcional(fechaEnvio.getText(), "Fecha envío");
            pago = UI.fechaOpcional(fechaPago.getText(), "Fecha pago");
        } catch (IllegalArgumentException e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
            return;
        }
        String deleg = delegacion.getText().trim();
        UI.enSegundoPlano(this, "No se pudieron guardar las fechas", () -> {
            Venta r = new ApiClient().actualizarFechasVenta(v.id(), pago, envio, deleg);
            Sesion.anotar("Fechas del pedido " + v.id() + " actualizadas");
            return r;
        }, r -> {
            cartas.show(this, "lista");
            recargar();
        });
    }
}
