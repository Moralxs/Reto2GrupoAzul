package interfaz;

import java.awt.BorderLayout;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import api.ApiClient;
import modelo.Producto;

class ProductosPanel extends JPanel {
    private final DefaultTableModel modelo = UI.modelo(
            new String[]{"Tipo", "Código", "Nombre", "Precio (€)", "Existencias"}, new Object[0][]);
    private final JButton actualizar = UI.boton("Actualizar", true);

    ProductosPanel() {
        super(new BorderLayout());
        UI.ayuda(actualizar, "Volver a cargar el catálogo de la API (F5)", 'A');
        UI.atajo(this, "F5", this::cargar);
        actualizar.addActionListener(e -> cargar());
        add(UI.pagina("Productos", new JScrollPane(UI.tabla(modelo)), actualizar));
        cargar();
    }

    private void cargar() {
        actualizar.setEnabled(false);
        // La llamada va en segundo plano para no bloquear la ventana
        new SwingWorker<List<Producto>, Void>() {
            @Override protected List<Producto> doInBackground() throws Exception {
                return new ApiClient().listarProductos();
            }

            @Override protected void done() {
                actualizar.setEnabled(true);
                try {
                    List<Producto> productos = get();
                    modelo.setRowCount(0);
                    productos.stream()
                            .sorted(Comparator.comparing((Producto p) -> String.valueOf(p.tipo())))
                            .forEach(p -> modelo.addRow(new Object[]{
                                    p.tipo(), p.sku(), p.nombre(), p.precioVenta(), p.stockActual()}));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    JOptionPane.showMessageDialog(ProductosPanel.this,
                            "No se pudieron cargar los productos: " + e.getCause().getMessage());
                }
            }
        }.execute();
    }
}
