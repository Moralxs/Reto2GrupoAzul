package interfaz;

import java.awt.*;
import javax.swing.*;
import java.io.*;
import util.Registro;

/** Pantallas sencillas. */
final class Paginas {
    static JPanel inicio() {
        JPanel tarjetas = new JPanel(new GridLayout(1, 3, 12, 0));
        tarjetas.setOpaque(false);
        String[][] kpis = {{"Ventas del mes", "0 €"}, {"Pedidos pendientes", "1"}, {"Productos con poco stock", "0"}};
        for (String[] k : kpis) {
            JLabel l = new JLabel("<html><center>" + k[0] + "<br><h1>" + k[1] + "</h1></center></html>",
                    SwingConstants.CENTER);
            l.setOpaque(true);
            l.setBackground(Color.WHITE);
            l.setPreferredSize(new Dimension(0, 120));
            tarjetas.add(l);
        }
        JPanel c = new JPanel(new BorderLayout());
        c.setOpaque(false);
        c.add(tarjetas, BorderLayout.NORTH);
        return UI.pagina("Inicio", c);
    }

    static JPanel informes() {
        JComboBox<String> tipo = new JComboBox<>(new String[]{
                "Ventas por comercial", "Ventas por partner", "Ventas por producto"});
        JButton exportar = UI.boton("Exportar", true);
        exportar.addActionListener(e -> UI.pendiente(exportar));
        JTable t = UI.tabla(UI.modelo(new String[]{"Concepto", "Unidades", "Importe"}, new Object[0][]));
        return UI.pagina("Informes", new JScrollPane(t), tipo, exportar);
    }

    static JPanel actividad() {
        JTextArea log = new JTextArea();
        log.setEditable(false);
        Runnable cargar = () -> {
            try {
                log.setText(String.join("\n", Registro.leer()));
            } catch (IOException e) {
                log.setText("No se pudo leer el registro: " + e.getMessage());
            }
        };
        JButton actualizar = UI.boton("Actualizar", false);
        actualizar.addActionListener(e -> cargar.run());
        JButton html = UI.boton("Exportar a HTML", true);
        html.addActionListener(e -> {
            JFileChooser selector = new JFileChooser();
            selector.setSelectedFile(new File("actividad.html"));
            if (selector.showSaveDialog(html) != JFileChooser.APPROVE_OPTION) return;
            try {
                Registro.exportarHtml(selector.getSelectedFile().toPath());
                JOptionPane.showMessageDialog(html, "Registro exportado.");
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(html, "No se pudo exportar: " + ex.getMessage());
            }
        });
        cargar.run();
        return UI.pagina("Actividad", new JScrollPane(log), actualizar, html);
    }

    static JPanel configuracion() {
        JTabbedPane pestanas = new JTabbedPane();
        pestanas.addTab("Empresa", UI.formulario(
                new String[]{"Nombre", "Delegación", "Dirección", "Teléfono", "Email"},
                new JComponent[]{new JTextField("Decasport"), new JTextField("Gipuzkoa"),
                        new JTextField(), new JTextField(), new JTextField()}));
        pestanas.addTab("Usuarios y roles", new JScrollPane(UI.tabla(UI.modelo(
                new String[]{"Usuario", "Rol"}, new Object[][]{{"admin", "Administrador"}, {"iker", "Comercial"}}))));
        pestanas.addTab("Conexión", UI.formulario(new String[]{"URL de la API"},
                new JComponent[]{new JTextField("http://localhost:3000")}));
        JButton copia = UI.boton("Copia de seguridad", false);
        JButton probar = UI.boton("Probar conexión", false);
        JButton guardar = UI.boton("Guardar", true);
        for (JButton b : new JButton[]{copia, probar, guardar}) b.addActionListener(e -> UI.pendiente(b));
        return UI.pagina("Configuración", pestanas, copia, probar, guardar);
    }
}
