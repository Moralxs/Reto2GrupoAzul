package interfaz;

import java.awt.*;
import javax.swing.*;
import java.io.*;
import api.ApiClient;
import util.Config;
import util.Registro;
import util.Sesion;

/** Pantallas sencillas. */
final class Paginas {
    static JPanel inicio() {
        return new InicioPanel();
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
                new JComponent[]{new JTextField("Decasport"), new JTextField("Bizkaia"),
                        new JTextField(), new JTextField(), new JTextField()}));
        pestanas.addTab("Usuarios y roles", new JScrollPane(UI.tabla(UI.modelo(Comerciales.COLUMNAS, Comerciales.filas()))));
        JTextField url = new JTextField(Config.get("api.url", ApiClient.URL_POR_DEFECTO), 30);
        JPasswordField token = new JPasswordField(Config.get("api.token", ""), 30);
        pestanas.addTab("Conexión", UI.formulario(new String[]{"URL de la API (con /api)", "Token"},
                new JComponent[]{url, token}));
        JButton probar = UI.boton("Probar conexión", false);
        JButton guardar = UI.boton("Guardar", true);
        guardar.addActionListener(e -> {
            try {
                Config.guardar("api.url", url.getText().trim());
                Config.guardar("api.token", new String(token.getPassword()).trim());
                Sesion.anotar("Configuración de conexión guardada");
                JOptionPane.showMessageDialog(guardar, "Guardado en " + Config.CARPETA.resolve("config.properties"));
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(guardar, "No se pudo guardar: " + ex.getMessage());
            }
        });
        probar.addActionListener(e -> {
            probar.setEnabled(false);
            UI.enSegundoPlano(probar, "Error", () -> new ApiClient().salud(),
                    ok -> JOptionPane.showMessageDialog(probar, ok
                            ? "La API responde en " + Config.get("api.url", ApiClient.URL_POR_DEFECTO)
                            : "La API no responde. ¿Está encendida? ¿Has guardado la URL?"),
                    () -> probar.setEnabled(true));
        });
        return UI.pagina("Configuración", pestanas, probar, guardar);
    }
}
