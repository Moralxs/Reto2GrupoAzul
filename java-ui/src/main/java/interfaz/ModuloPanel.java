package interfaz;

import java.awt.*;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.*;

/** Listado con buscador y ficha, reutilizado en varios módulos. */
class ModuloPanel extends JPanel {
    ModuloPanel(String titulo, String[] columnas, Object[][] datos) {
        super(new BorderLayout());
        DefaultTableModel modelo = UI.modelo(columnas, datos);
        JTable tabla = UI.tabla(modelo);
        TableRowSorter<DefaultTableModel> orden = new TableRowSorter<>(modelo);
        tabla.setRowSorter(orden);

        JTextField buscar = new JTextField(18);
        buscar.setToolTipText("Buscar");
        buscar.getDocument().addDocumentListener(new DocumentListener() {
            void filtrar() { orden.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(buscar.getText()))); }
            public void insertUpdate(DocumentEvent e) { filtrar(); }
            public void removeUpdate(DocumentEvent e) { filtrar(); }
            public void changedUpdate(DocumentEvent e) { filtrar(); }
        });

        JButton nuevo = UI.boton("Nuevo", true);
        JButton editar = UI.boton("Editar", false);
        JButton borrar = UI.boton("Eliminar", false);
        nuevo.addActionListener(e -> ficha(titulo, columnas, null));
        editar.addActionListener(e -> {
            int f = tabla.getSelectedRow();
            if (f < 0) { JOptionPane.showMessageDialog(this, "Selecciona una fila."); return; }
            Object[] valores = new Object[columnas.length];
            for (int c = 0; c < columnas.length; c++) valores[c] = tabla.getValueAt(f, c);
            ficha(titulo, columnas, valores);
        });
        borrar.addActionListener(e -> UI.pendiente(this));

        add(UI.pagina(titulo, new JScrollPane(tabla),
                new JLabel("Buscar"), buscar, nuevo, editar, borrar));
    }

    private void ficha(String titulo, String[] columnas, Object[] valores) {
        JComponent[] campos = new JComponent[columnas.length];
        for (int i = 0; i < columnas.length; i++)
            campos[i] = new JTextField(valores == null ? "" : String.valueOf(valores[i]), 24);
        int r = JOptionPane.showConfirmDialog(this, UI.formulario(columnas, campos),
                titulo + (valores == null ? " - Alta" : " - Edición"),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (r == JOptionPane.OK_OPTION) UI.pendiente(this);
    }
}
