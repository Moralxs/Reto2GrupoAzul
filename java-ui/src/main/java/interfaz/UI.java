package interfaz;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/** Colores y componentes comunes para que todas las ventanas sean iguales. */
final class UI {
    static final Color PRINCIPAL = new Color(0x714B67);
    static final Color FONDO = new Color(0xF6F5F7);

    static void instalar() {
        Font f = new Font(Font.SANS_SERIF, Font.PLAIN, 14);
        for (String k : new String[]{"Label", "Button", "TextField", "PasswordField", "Table",
                "TableHeader", "ComboBox", "TextArea", "TabbedPane"})
            UIManager.put(k + ".font", f);
    }

    static JButton boton(String texto, boolean principal) {
        JButton b = new JButton(texto);
        if (principal) {
            b.setBackground(PRINCIPAL);
            b.setForeground(Color.WHITE);
            b.setOpaque(true);
            b.setBorder(new EmptyBorder(7, 16, 7, 16));
        }
        return b;
    }

    static JPanel pagina(String titulo, JComponent contenido, JComponent... acciones) {
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setBackground(FONDO);
        p.setBorder(new EmptyBorder(16, 20, 16, 20));
        JPanel cab = fila(FlowLayout.RIGHT, acciones);
        JLabel t = new JLabel(titulo);
        t.setFont(t.getFont().deriveFont(Font.BOLD, 22f));
        JPanel arriba = new JPanel(new BorderLayout());
        arriba.setOpaque(false);
        arriba.add(t, BorderLayout.WEST);
        arriba.add(cab, BorderLayout.EAST);
        p.add(arriba, BorderLayout.NORTH);
        p.add(contenido);
        return p;
    }

    static JPanel fila(int alineacion, JComponent... cs) {
        JPanel p = new JPanel(new FlowLayout(alineacion, 8, 0));
        p.setOpaque(false);
        for (JComponent c : cs) p.add(c);
        return p;
    }

    /** Formulario de etiqueta y campo. */
    static JPanel formulario(String[] etiquetas, JComponent[] campos) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(new EmptyBorder(16, 16, 16, 16));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 5, 5, 5);
        g.fill = GridBagConstraints.HORIZONTAL;
        for (int i = 0; i < etiquetas.length; i++) {
            JLabel l = new JLabel(etiquetas[i]);
            l.setLabelFor(campos[i]);
            g.gridy = i;
            g.gridx = 0; g.weightx = 0; p.add(l, g);
            g.gridx = 1; g.weightx = 1; p.add(campos[i], g);
        }
        return p;
    }

    static DefaultTableModel modelo(String[] columnas, Object[][] datos) {
        return new DefaultTableModel(datos, columnas) {
            @Override public boolean isCellEditable(int f, int c) { return false; }
        };
    }

    static JTable tabla(DefaultTableModel m) {
        JTable t = new JTable(m);
        t.setRowHeight(28);
        t.setAutoCreateRowSorter(true);
        t.setFillsViewportHeight(true);
        return t;
    }

    static void pendiente(Component padre) {
        JOptionPane.showMessageDialog(padre, "Esta función todavía no está conectada.");
    }
}
