package interfaz;

import java.awt.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import modelo.LineaPresupuesto;
import modelo.Presupuesto;
import modelo.Producto;
import util.Dinero;

/**
 * Tabla de líneas con «Añadir producto», «Cambiar cantidad» y «Quitar línea», y totales con IVA.
 * La usan el presupuesto y el pedido. Un producto solo aparece una vez (la API rechaza líneas repetidas).
 */
class LineasEditor extends JPanel {
    private final List<LineaPresupuesto> lineas = new ArrayList<>();
    private final List<Producto> productos = new ArrayList<>();
    private final DefaultTableModel modelo = UI.modelo(
            new String[]{"Código", "Producto", "Cantidad", "Precio", "Subtotal"}, new Object[0][]);
    private final JTable tabla = UI.tabla(modelo);
    private final JLabel totales = new JLabel(" ", SwingConstants.RIGHT);
    private final JButton anadir = UI.boton("Añadir producto", false);
    private final JButton cantidad = UI.boton("Cambiar cantidad", false);
    private final JButton quitar = UI.boton("Quitar línea", false);
    /** En el pedido no se puede pedir más de lo que hay; en el presupuesto solo se avisa. */
    private final boolean limitarStock;

    LineasEditor(boolean limitarStock) {
        super(new BorderLayout(0, 8));
        this.limitarStock = limitarStock;
        setOpaque(false);
        tabla.setAutoCreateRowSorter(false);
        totales.setFont(totales.getFont().deriveFont(Font.BOLD, 16f));
        UI.ayuda(anadir, "Añadir un producto del catálogo", 'D');
        UI.ayuda(cantidad, "Cambiar la cantidad de la línea seleccionada", 'R');
        UI.ayuda(quitar, "Quitar la línea seleccionada", 'Q');
        tabla.getAccessibleContext().setAccessibleName("Líneas del documento");
        anadir.addActionListener(e -> anadir());
        cantidad.addActionListener(e -> cambiarCantidad());
        quitar.addActionListener(e -> {
            int f = UI.seleccion(tabla, "Selecciona una línea.");
            if (f >= 0) { lineas.remove(f); pintar(); }
        });
        add(UI.fila(FlowLayout.LEFT, anadir, cantidad, quitar), BorderLayout.NORTH);
        add(new JScrollPane(tabla));
        add(totales, BorderLayout.SOUTH);
        pintar();
    }

    void setProductos(List<Producto> lista) {
        productos.clear();
        productos.addAll(lista);
    }

    void setLineas(List<LineaPresupuesto> nuevas) {
        lineas.clear();
        lineas.addAll(nuevas);
        pintar();
    }

    List<LineaPresupuesto> getLineas() {
        return List.copyOf(lineas);
    }

    void setEditable(boolean si) {
        anadir.setVisible(si);
        cantidad.setVisible(si);
        quitar.setVisible(si);
    }

    BigDecimal base() {
        return lineas.stream().map(LineaPresupuesto::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void anadir() {
        if (productos.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No hay productos cargados de la API.");
            return;
        }
        JComboBox<UI.Opcion<Producto>> producto = UI.combo(productos.stream()
                .map(p -> new UI.Opcion<>(p, p.sku() + " · " + p.nombre() + " · " + Dinero.formatear(p.precioVenta())
                        + " · stock " + p.stockActual()))
                .toList(), null);
        JSpinner unidades = new JSpinner(new SpinnerNumberModel(1, 1, 9999, 1));
        if (!UI.dialogo(this, "Añadir producto",
                UI.formulario(new String[]{"Producto", "Cantidad"}, new JComponent[]{producto, unidades}))) return;
        Producto p = UI.valor(producto);
        int pedidas = (Integer) unidades.getValue();
        int i = indice(p.id());
        int total = pedidas + (i >= 0 ? lineas.get(i).cantidad() : 0);
        if (!comprobarStock(p, total)) return;
        LineaPresupuesto l = new LineaPresupuesto(p.id(), p.sku(), p.nombre(), total, p.precioVenta());
        if (i >= 0) lineas.set(i, l); else lineas.add(l);
        pintar();
    }

    private void cambiarCantidad() {
        int f = UI.seleccion(tabla, "Selecciona una línea.");
        if (f < 0) return;
        LineaPresupuesto l = lineas.get(f);
        JSpinner unidades = new JSpinner(new SpinnerNumberModel(l.cantidad(), 1, 9999, 1));
        if (!UI.dialogo(this, "Cantidad de " + l.sku(), unidades)) return;
        int n = (Integer) unidades.getValue();
        Producto p = productos.stream().filter(x -> x.id() == l.productoId()).findFirst().orElse(null);
        if (p != null && !comprobarStock(p, n)) return;
        lineas.set(f, new LineaPresupuesto(l.productoId(), l.sku(), l.nombre(), n, l.precioUnitario()));
        pintar();
    }

    private boolean comprobarStock(Producto p, int unidades) {
        if (unidades <= p.stockActual()) return true;
        String aviso = "Solo quedan " + p.stockActual() + " unidades de " + p.sku() + ".";
        if (limitarStock) {
            JOptionPane.showMessageDialog(this, aviso);
            return false;
        }
        return UI.confirmar(this, aviso + "\n¿Presupuestar igualmente? Habrá que reponer antes del pedido.");
    }

    private int indice(long productoId) {
        for (int i = 0; i < lineas.size(); i++) if (lineas.get(i).productoId() == productoId) return i;
        return -1;
    }

    private void pintar() {
        modelo.setRowCount(0);
        for (LineaPresupuesto l : lineas)
            modelo.addRow(new Object[]{l.sku(), l.nombre(), l.cantidad(),
                    Dinero.formatear(l.precioUnitario()), Dinero.formatear(l.subtotal())});
        BigDecimal base = base();
        BigDecimal iva = base.multiply(Presupuesto.IVA).setScale(2, RoundingMode.HALF_UP);
        totales.setText("Base " + Dinero.formatear(base) + "   IVA 21 % " + Dinero.formatear(iva)
                + "   Total " + Dinero.formatear(base.add(iva)));
    }
}
