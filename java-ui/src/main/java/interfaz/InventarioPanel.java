package interfaz;

import java.awt.BorderLayout;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.stream.Collectors;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import api.ApiClient;
import modelo.Inventario;
import modelo.Producto;

/** Movimientos de inventario (solo lectura), con el mismo esquema que ProductosPanel. */
class InventarioPanel extends JPanel {
    private final DefaultTableModel modelo = UI.modelo(
            new String[]{"Fecha", "Producto", "Tipo", "Cantidad"}, new Object[0][]);
    private final JButton actualizar = UI.boton("Actualizar", true);

    InventarioPanel() {
        super(new BorderLayout());
        UI.ayuda(actualizar, "Volver a cargar los movimientos (F5)", 'A');
        UI.atajo(this, "F5", this::cargar);
        actualizar.addActionListener(e -> cargar());
        add(UI.pagina("Inventario", new JScrollPane(UI.tabla(modelo)), actualizar));
        cargar();
    }

    private void cargar() {
        actualizar.setEnabled(false);
        // La llamada va en segundo plano para no bloquear la ventana
        new SwingWorker<Object[], Void>() {
            @Override protected Object[] doInBackground() throws Exception {
                var api = new ApiClient();
                return new Object[]{api.listarInventario(), api.listarProductos()};
            }

            @Override @SuppressWarnings("unchecked") protected void done() {
                actualizar.setEnabled(true);
                try {
                    Object[] r = get();
                    Map<Long, String> nombres = ((List<Producto>) r[1]).stream()
                            .collect(Collectors.toMap(Producto::id, Producto::nombre, (a, b) -> a));
                    modelo.setRowCount(0);
                    for (Inventario i : (List<Inventario>) r[0])
                        modelo.addRow(new Object[]{i.fecha(),
                                nombres.getOrDefault(i.productoId(), "Producto " + i.productoId()),
                                i.tipo(), i.cantidad()});
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    JOptionPane.showMessageDialog(InventarioPanel.this,
                            "No se pudo cargar el inventario: " + e.getCause().getMessage());
                }
            }
        }.execute();
    }
}
