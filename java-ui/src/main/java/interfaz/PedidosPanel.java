package interfaz;

import java.awt.*;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.stream.Collectors;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import api.ApiClient;
import modelo.Cliente;
import modelo.Venta;
import util.Dinero;

class PedidosPanel extends JPanel {
    private final CardLayout cartas = new CardLayout();
    private final DefaultTableModel modeloVentas = UI.modelo(
            new String[]{"Nº", "Fecha", "Cliente", "Total", "Estado"}, new Object[0][]);
    private final JTable listaVentas = UI.tabla(modeloVentas);
    private final List<Venta> ventas = new java.util.ArrayList<>();
    private final JButton actualizar = UI.boton("Actualizar", false);
    private final JButton estado = UI.boton("Cambiar estado", false);
    private final JButton eliminar = UI.boton("Eliminar", false);

    PedidosPanel() {
        setLayout(cartas);
        JButton nuevo = UI.boton("Nuevo pedido", true);
        JButton abrir = UI.boton("Abrir", false);
        nuevo.addActionListener(e -> cartas.show(this, "ficha"));
        abrir.addActionListener(e -> cartas.show(this, "ficha"));
        actualizar.addActionListener(e -> cargar());
        estado.addActionListener(e -> seleccionada(this::cambiarEstado));
        eliminar.addActionListener(e -> seleccionada(this::eliminar));
        add(UI.pagina("Pedidos", new JScrollPane(listaVentas), actualizar, nuevo, abrir, estado, eliminar), "lista");
        add(ficha(), "ficha");
        cargar();
    }

    private void seleccionada(java.util.function.Consumer<Venta> accion) {
        int f = listaVentas.getSelectedRow();
        if (f < 0) {
            JOptionPane.showMessageDialog(this, "Selecciona un pedido.");
            return;
        }
        accion.accept(ventas.get(listaVentas.convertRowIndexToModel(f)));
    }

    private void cambiarEstado(Venta v) {
        String nuevo = JOptionPane.showInputDialog(this, "Nuevo estado del pedido " + v.id() + ":", v.estado());
        if (nuevo == null || nuevo.isBlank()) return;
        escribir("No se pudo cambiar el estado", () -> new ApiClient().cambiarEstadoVenta(v.id(), nuevo.trim()));
    }

    private void eliminar(Venta v) {
        if (JOptionPane.showConfirmDialog(this, "¿Eliminar el pedido " + v.id() + "?", "Pedidos",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        escribir("No se pudo eliminar", () -> { new ApiClient().eliminarVenta(v.id()); return null; });
    }

    private void escribir(String error, java.util.concurrent.Callable<?> operacion) {
        activar(false);
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws Exception { operacion.call(); return null; }

            @Override protected void done() {
                try {
                    get();
                    cargar();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    activar(true);
                    JOptionPane.showMessageDialog(PedidosPanel.this, error + ": " + e.getCause().getMessage());
                }
            }
        }.execute();
    }

    private void cargar() {
        activar(false);
        // Se piden ventas y clientes para mostrar el nombre del cliente en vez de su número
        new SwingWorker<Object[], Void>() {
            @Override protected Object[] doInBackground() throws Exception {
                var api = new ApiClient();
                return new Object[]{api.listarVentas(), api.listarClientes()};
            }

            @Override @SuppressWarnings("unchecked") protected void done() {
                activar(true);
                try {
                    Object[] r = get();
                    Map<Long, String> nombres = ((List<Cliente>) r[1]).stream()
                            .collect(Collectors.toMap(Cliente::id, Cliente::razonSocial, (a, b) -> a));
                    ventas.clear();
                    ventas.addAll((List<Venta>) r[0]);
                    modeloVentas.setRowCount(0);
                    for (Venta v : ventas)
                        modeloVentas.addRow(new Object[]{v.id(), v.fecha(),
                                nombres.getOrDefault(v.clienteId(), "Cliente " + v.clienteId()),
                                Dinero.formatear(v.total()), v.estado()});
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    JOptionPane.showMessageDialog(PedidosPanel.this,
                            "No se pudieron cargar los pedidos: " + e.getCause().getMessage());
                }
            }
        }.execute();
    }

    private void activar(boolean si) {
        actualizar.setEnabled(si);
        estado.setEnabled(si);
        eliminar.setEnabled(si);
    }

    private JPanel ficha() {
        JPanel cabecera = UI.formulario(
                new String[]{"Partner", "Comercial", "Delegación", "Fecha pedido", "Fecha envío", "Fecha pago"},
                new JComponent[]{new JComboBox<>(new String[]{"Deportes Ane", "Mendi Sport"}),
                        new JComboBox<>(new String[]{"Iker", "Leire"}), new JTextField("Gipuzkoa"),
                        new JTextField(java.time.LocalDate.now().toString()), new JTextField(), new JTextField()});
        JTable lineas = UI.tabla(UI.modelo(
                new String[]{"Código", "Producto", "Cantidad", "Precio", "Subtotal"},
                new Object[][]{{"BAL01", "Balón de fútbol", 3, "19,90", "59,70"}}));

        JButton volver = UI.boton("Volver", false);
        JButton anadir = UI.boton("Añadir producto", false);
        JButton quitar = UI.boton("Quitar línea", false);
        JButton confirmar = UI.boton("Confirmar pedido", true);
        volver.addActionListener(e -> cartas.show(this, "lista"));
        for (JButton b : new JButton[]{anadir, quitar, confirmar}) b.addActionListener(e -> UI.pendiente(this));

        JLabel total = new JLabel("Total: 59,70 €", SwingConstants.RIGHT);
        total.setFont(total.getFont().deriveFont(Font.BOLD, 18f));
        JPanel abajo = new JPanel(new BorderLayout(0, 8));
        abajo.add(UI.fila(FlowLayout.LEFT, anadir, quitar), BorderLayout.NORTH);
        abajo.add(new JScrollPane(lineas));
        abajo.add(total, BorderLayout.SOUTH);

        JPanel cuerpo = new JPanel(new BorderLayout(0, 8));
        cuerpo.add(cabecera, BorderLayout.NORTH);
        cuerpo.add(abajo);
        return UI.pagina("Pedido", cuerpo, volver, confirmar);
    }
}
