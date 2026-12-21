package interfaz;

import java.awt.*;
import java.io.File;
import java.io.IOException;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import util.Registro;
import util.Sesion;

/** Pantallas sencillas. */
final class Paginas {
    private Paginas() {}

    /** Registro de actividad (fichero de texto plano fecha;usuario;acción) en tabla, con buscador y exportación a HTML. */
    static JPanel actividad() {
        DefaultTableModel modelo = UI.modelo(new String[]{"Fecha", "Usuario", "Acción"}, new Object[0][]);
        JTable tabla = UI.tabla(modelo);
        tabla.getColumnModel().getColumn(2).setPreferredWidth(600);
        JLabel total = new JLabel(" ");
        Runnable cargar = () -> {
            modelo.setRowCount(0);
            try {
                var lineas = Registro.leer();
                // Lo último, arriba
                for (int i = lineas.size() - 1; i >= 0; i--) modelo.addRow(lineas.get(i).split(";", 3));
                total.setText(lineas.size() + " acciones registradas en " + Registro.FICHERO);
            } catch (IOException e) {
                total.setText("No se pudo leer el registro: " + e.getMessage());
            }
        };
        JButton actualizar = UI.boton("Actualizar", false);
        UI.ayuda(actualizar, "Volver a leer el fichero", 'A');
        actualizar.addActionListener(e -> cargar.run());
        JButton html = UI.boton("Exportar a HTML", true);
        UI.ayuda(html, "Guardar el registro como página HTML", 'H');
        html.addActionListener(e -> {
            JFileChooser selector = new JFileChooser();
            selector.setSelectedFile(new File("actividad.html"));
            if (selector.showSaveDialog(html) != JFileChooser.APPROVE_OPTION) return;
            try {
                Registro.exportarHtml(selector.getSelectedFile().toPath());
                Sesion.anotar("Registro de actividad exportado a HTML");
                JOptionPane.showMessageDialog(html, "Registro exportado.");
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(html, "No se pudo exportar: " + ex.getMessage());
            }
        });
        cargar.run();
        JPanel centro = new JPanel(new BorderLayout(0, 8));
        centro.setOpaque(false);
        centro.add(UI.fila(FlowLayout.LEFT, new JLabel("Buscar"), UI.buscador(tabla)), BorderLayout.NORTH);
        centro.add(new JScrollPane(tabla));
        centro.add(total, BorderLayout.SOUTH);
        JPanel p = UI.pagina("Actividad", centro, actualizar, html);
        p.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentShown(java.awt.event.ComponentEvent e) { cargar.run(); }
        });
        return p;
    }
}
