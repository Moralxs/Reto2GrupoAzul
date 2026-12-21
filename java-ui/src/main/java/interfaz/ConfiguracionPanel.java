package interfaz;

import api.ApiClient;
import erp.Usuarios;
import erp.Usuarios.Cuenta;
import erp.Usuarios.Rol;
import java.awt.*;
import java.io.File;
import java.util.Arrays;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import util.Config;
import util.CopiaSeguridad;
import util.Empresa;
import util.Sesion;

/**
 * Parámetros iniciales del ERP: datos de empresa, usuarios y roles, conexión con la API y copias de seguridad.
 * Solo la ve quien tiene el permiso CONFIGURACION (administración).
 */
class ConfiguracionPanel extends JPanel {
    private final DefaultTableModel modeloUsuarios = UI.modelo(Comerciales.COLUMNAS, new Object[0][]);
    private final JTable tablaUsuarios = UI.tabla(modeloUsuarios);

    ConfiguracionPanel() {
        super(new BorderLayout());
        JTabbedPane pestanas = new JTabbedPane();
        pestanas.addTab("Empresa", empresa());
        pestanas.addTab("Usuarios y roles", usuarios());
        pestanas.addTab("Conexión", conexion());
        pestanas.addTab("Copias de seguridad", copias());
        pestanas.setMnemonicAt(0, 'M');
        pestanas.setMnemonicAt(1, 'U');
        pestanas.setMnemonicAt(2, 'X');
        pestanas.setMnemonicAt(3, 'C');
        add(UI.pagina("Configuración", pestanas));
    }

    // ---------- Empresa ----------

    private JPanel empresa() {
        JTextField nombre = new JTextField(Empresa.nombre(), 28), delegacion = new JTextField(Empresa.delegacion()),
                direccion = new JTextField(Empresa.direccion()), telefono = new JTextField(Empresa.telefono()),
                email = new JTextField(Empresa.email()), cif = new JTextField(Empresa.cif());
        JButton guardar = UI.boton("Guardar empresa", true);
        UI.ayuda(guardar, "Guardar los datos de la empresa", 'G');
        guardar.addActionListener(e -> {
            try {
                Empresa.guardar(nombre.getText(), delegacion.getText(), direccion.getText(), telefono.getText(),
                        email.getText(), cif.getText());
                Sesion.anotar("Datos de empresa actualizados");
                JOptionPane.showMessageDialog(this, "Datos guardados. Se usan en presupuestos y emails.");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "No se pudo guardar: " + ex.getMessage());
            }
        });
        JPanel p = conBoton(UI.formulario(new String[]{"Nombre", "Delegación", "Dirección", "Teléfono", "Email", "CIF"},
                new JComponent[]{nombre, delegacion, direccion, telefono, email, cif}), guardar);
        return p;
    }

    // ---------- Usuarios ----------

    private JPanel usuarios() {
        JButton nuevo = UI.boton("Nuevo usuario", true);
        JButton editar = UI.boton("Editar", false);
        JButton clave = UI.boton("Cambiar contraseña", false);
        UI.ayuda(nuevo, "Dar de alta un usuario", 'N');
        UI.ayuda(editar, "Cambiar nombre, rol o activar/desactivar", 'E');
        UI.ayuda(clave, "Poner una contraseña nueva", 'O');
        nuevo.addActionListener(e -> fichaUsuario(null));
        editar.addActionListener(e -> usuarioSeleccionado().ifPresent(this::fichaUsuario));
        clave.addActionListener(e -> usuarioSeleccionado().ifPresent(this::cambiarClave));
        UI.alDobleClic(tablaUsuarios, () -> usuarioSeleccionado().ifPresent(this::fichaUsuario));
        pintarUsuarios();

        JTextArea roles = new JTextArea(String.join("\n",
                "Administrador: todo (configuración, borrar, ver lo de todos, actividad).",
                "Comercial: oportunidades, presupuestos, seguimiento, pedidos, clientes y partners. Solo ve lo suyo.",
                "Almacén: consulta pedidos y cambia su estado (entregado), productos e inventario.",
                "Los usuarios están en memoria (la API no tiene usuarios): los cambios duran hasta cerrar la aplicación."));
        roles.setEditable(false);
        roles.setOpaque(false);
        roles.setLineWrap(true);
        roles.setWrapStyleWord(true);
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        p.add(UI.fila(FlowLayout.LEFT, nuevo, editar, clave), BorderLayout.NORTH);
        p.add(new JScrollPane(tablaUsuarios));
        p.add(roles, BorderLayout.SOUTH);
        return p;
    }

    private void pintarUsuarios() {
        modeloUsuarios.setRowCount(0);
        for (Object[] f : Comerciales.filas()) modeloUsuarios.addRow(f);
    }

    private java.util.Optional<Cuenta> usuarioSeleccionado() {
        int f = UI.seleccion(tablaUsuarios, "Selecciona un usuario.");
        if (f < 0) return java.util.Optional.empty();
        return Usuarios.porId((Long) modeloUsuarios.getValueAt(f, 0));
    }

    private void fichaUsuario(Cuenta original) {
        JTextField usuario = new JTextField(original == null ? "" : original.usuario(), 20);
        JTextField nombre = new JTextField(original == null ? "" : original.nombre());
        JComboBox<Rol> rol = new JComboBox<>(Rol.values());
        rol.setSelectedItem(original == null ? Rol.VENTAS : original.rol());
        JTextField delegacion = new JTextField(original == null ? Empresa.delegacion() : original.delegacion());
        JTextField email = new JTextField(original == null ? "" : original.email());
        JCheckBox activo = new JCheckBox("Puede entrar", original == null || original.activo());
        JPasswordField clave = new JPasswordField();
        usuario.setEnabled(original == null);
        String[] etiquetas = original == null
                ? new String[]{"Usuario", "Nombre", "Rol", "Delegación", "Email", "Activo", "Contraseña"}
                : new String[]{"Usuario", "Nombre", "Rol", "Delegación", "Email", "Activo"};
        JComponent[] campos = original == null
                ? new JComponent[]{usuario, nombre, rol, delegacion, email, activo, clave}
                : new JComponent[]{usuario, nombre, rol, delegacion, email, activo};
        if (!UI.dialogo(this, original == null ? "Nuevo usuario" : "Editar " + original.usuario(),
                UI.formulario(etiquetas, campos))) return;
        char[] c = clave.getPassword();
        try {
            Cuenta g = Usuarios.guardar(new Cuenta(original == null ? 0 : original.id(), usuario.getText(), nombre.getText(),
                    (Rol) rol.getSelectedItem(), delegacion.getText().trim(), email.getText().trim(), null, null,
                    activo.isSelected()), original == null ? c : null);
            Sesion.refrescar();
            Sesion.anotar((original == null ? "Alta" : "Edición") + " del usuario " + g.usuario() + " (" + g.rol() + ")");
            pintarUsuarios();
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage());
        } finally {
            Arrays.fill(c, ' ');
        }
    }

    private void cambiarClave(Cuenta cuenta) {
        JPasswordField nueva = new JPasswordField(20), repetir = new JPasswordField(20);
        if (!UI.dialogo(this, "Contraseña de " + cuenta.usuario(),
                UI.formulario(new String[]{"Nueva contraseña", "Repítela"}, new JComponent[]{nueva, repetir}))) return;
        char[] a = nueva.getPassword(), b = repetir.getPassword();
        try {
            if (!Arrays.equals(a, b)) throw new IllegalArgumentException("Las contraseñas no coinciden.");
            Usuarios.guardar(cuenta, a);
            Sesion.anotar("Contraseña cambiada para " + cuenta.usuario());
            JOptionPane.showMessageDialog(this, "Contraseña cambiada.");
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage());
        } finally {
            Arrays.fill(a, ' ');
            Arrays.fill(b, ' ');
        }
    }

    // ---------- Conexión ----------

    private JPanel conexion() {
        JTextField url = new JTextField(Config.get("api.url", ApiClient.URL_POR_DEFECTO), 32);
        JPasswordField token = new JPasswordField(Config.get("api.token", ""), 32);
        JButton probar = UI.boton("Probar conexión", false);
        JButton guardar = UI.boton("Guardar conexión", true);
        UI.ayuda(probar, "Comprobar si la API responde (GET /api/health)", 'P');
        UI.ayuda(guardar, "Guardar URL y token", 'G');
        guardar.addActionListener(e -> {
            try {
                if (!url.getText().trim().matches("https?://.+")) throw new IllegalArgumentException("La URL tiene que empezar por http:// o https://");
                Config.guardar("api.url", url.getText().trim());
                Config.guardar("api.token", new String(token.getPassword()).trim());
                Sesion.anotar("Configuración de conexión guardada");
                JOptionPane.showMessageDialog(this, "Guardado en " + Config.CARPETA.resolve("config.properties"));
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "No se pudo guardar: " + ex.getMessage());
            }
        });
        probar.addActionListener(e -> {
            probar.setEnabled(false);
            UI.enSegundoPlano(this, "Error", () -> new ApiClient().salud(),
                    ok -> JOptionPane.showMessageDialog(this, ok
                            ? "La API responde en " + Config.get("api.url", ApiClient.URL_POR_DEFECTO)
                            : "La API no responde. ¿Está encendida? ¿Has guardado la URL?",
                            "Probar conexión", ok ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE),
                    () -> probar.setEnabled(true));
        });
        return conBoton(UI.formulario(new String[]{"URL de la API (con /api)", "Token (solo para escribir)"},
                new JComponent[]{url, token}), probar, guardar);
    }

    // ---------- Copias ----------

    private JPanel copias() {
        JTextArea info = new JTextArea(String.join("\n",
                "Se copian los datos que guarda esta aplicación en " + Config.CARPETA + ":",
                "oportunidades, presupuestos, seguimiento, agenda, configuración y registro de actividad.",
                "Clientes, productos y pedidos están en la API y se copian en el servidor.",
                "Al restaurar, antes se guarda automáticamente una copia de lo que hay ahora en " + Config.CARPETA.resolve("copias") + "."));
        info.setEditable(false);
        info.setOpaque(false);
        JButton crear = UI.boton("Crear copia", true);
        JButton restaurar = UI.boton("Restaurar copia", false);
        UI.ayuda(crear, "Guardar un .zip con fecha de los datos locales", 'R');
        UI.ayuda(restaurar, "Recuperar los datos de un .zip", 'S');
        crear.addActionListener(e -> {
            JFileChooser s = new JFileChooser();
            s.setSelectedFile(new File(CopiaSeguridad.nombreSugerido()));
            if (s.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
            UI.enSegundoPlano(this, "No se pudo crear la copia", () -> CopiaSeguridad.crear(s.getSelectedFile().toPath()),
                    n -> JOptionPane.showMessageDialog(this, "Copia creada y comprobada: " + n + " ficheros.\n" + s.getSelectedFile()));
        });
        restaurar.addActionListener(e -> {
            JFileChooser s = new JFileChooser();
            s.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Copias de Decasport (*.zip)", "zip"));
            if (s.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
            UI.enSegundoPlano(this, "No se pudo leer la copia", () -> CopiaSeguridad.contenido(s.getSelectedFile().toPath()), lista -> {
                if (!UI.confirmar(this, "La copia contiene:\n" + String.join("\n", lista.subList(0, Math.min(12, lista.size())))
                        + (lista.size() > 12 ? "\n…" : "") + "\n\n¿Sustituir los datos actuales por estos?")) return;
                UI.enSegundoPlano(this, "No se pudo restaurar", () -> CopiaSeguridad.restaurar(s.getSelectedFile().toPath()),
                        previa -> JOptionPane.showMessageDialog(this, "Copia restaurada. Lo que había antes está en:\n" + previa));
            });
        });
        return conBoton(info, crear, restaurar);
    }

    private static JPanel conBoton(JComponent contenido, JComponent... botones) {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        p.add(contenido, BorderLayout.NORTH);
        p.add(UI.fila(FlowLayout.LEFT, botones), BorderLayout.CENTER);
        JPanel envoltorio = new JPanel(new BorderLayout());
        envoltorio.add(p, BorderLayout.NORTH);
        return envoltorio;
    }
}
