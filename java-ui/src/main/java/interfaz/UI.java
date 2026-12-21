package interfaz;

import java.awt.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.Date;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.TableRowSorter;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/** Colores y componentes comunes para que todas las ventanas sean iguales. */
final class UI {
    static final Color PRINCIPAL = new Color(0x714B67);
    static final Color FONDO = new Color(0xF6F5F7);
    static final Color ERROR = new Color(0xB00020);
    static final Color OK = new Color(0x1E7B34);
    static final Color GRIS = new Color(0x6B6B6B);

    static void instalar() {
        Font f = new Font(Font.SANS_SERIF, Font.PLAIN, 14);
        for (String k : new String[]{"Label", "Button", "TextField", "PasswordField", "Table",
                "TableHeader", "ComboBox", "TextArea", "TabbedPane"})
            UIManager.put(k + ".font", f);
        // Contraste suficiente en campos de solo lectura (el gris por defecto apenas se lee)
        Color desactivado = new Color(0x4A4A4A);
        for (String k : new String[]{"TextField.inactiveForeground", "FormattedTextField.inactiveForeground",
                "ComboBox.disabledForeground", "TextArea.inactiveForeground", "Label.disabledForeground",
                "Spinner.disabledForeground"})
            UIManager.put(k, desactivado);
        UIManager.put("ToolTip.font", f.deriveFont(13f));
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
        return pagina(new JLabel(titulo), contenido, acciones);
    }

    /** Con la etiqueta del título por fuera, para poder cambiarla (alta / edición). */
    static JPanel pagina(JLabel t, JComponent contenido, JComponent... acciones) {
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setBackground(FONDO);
        p.setBorder(new EmptyBorder(16, 20, 16, 20));
        JPanel cab = fila(FlowLayout.RIGHT, acciones);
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

    /** Accesibilidad: tooltip, atajo Alt+letra y descripción para lectores de pantalla. */
    static void ayuda(AbstractButton b, String texto, char tecla) {
        b.setToolTipText(texto + " (Alt+" + tecla + ")");
        b.setMnemonic(tecla);
        b.getAccessibleContext().setAccessibleDescription(texto);
    }

    /** Doble clic o Enter sobre una fila de la tabla. */
    static void alDobleClic(JTable tabla, Runnable accion) {
        tabla.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && tabla.rowAtPoint(e.getPoint()) >= 0) accion.run();
            }
        });
        tabla.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("ENTER"), "abrir");
        tabla.getActionMap().put("abrir", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { accion.run(); }
        });
    }

    /** Atajo de teclado activo mientras la pantalla está visible (p. ej. "ctrl N", "F5"). */
    static void atajo(JComponent pantalla, String tecla, Runnable accion) {
        pantalla.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(tecla), tecla);
        pantalla.getActionMap().put(tecla, new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) {
                if (pantalla.isShowing()) accion.run();
            }
        });
    }

    /** Logo corporativo escalado al ancho pedido (null si falta el recurso). */
    static ImageIcon logo(int ancho) {
        var url = UI.class.getResource("/decasport.jpg");
        if (url == null) return null;
        ImageIcon original = new ImageIcon(url);
        int alto = original.getIconHeight() * ancho / original.getIconWidth();
        return new ImageIcon(original.getImage().getScaledInstance(ancho, alto, Image.SCALE_SMOOTH));
    }

    static void pendiente(Component padre) {
        JOptionPane.showMessageDialog(padre, "Esta función todavía no está conectada.");
    }

    /** Trabajo que puede fallar (llamada a la API o a disco). */
    interface Tarea<R> { R hacer() throws Exception; }

    /**
     * Ejecuta la tarea en un SwingWorker y, ya en el hilo de Swing, entrega el resultado.
     * Si falla, muestra «error: mensaje». alTerminar siempre se ejecuta (para reactivar botones).
     */
    static <R> void enSegundoPlano(Component padre, String error, Tarea<R> tarea, Consumer<R> ok, Runnable alTerminar) {
        new SwingWorker<R, Void>() {
            @Override protected R doInBackground() throws Exception { return tarea.hacer(); }

            @Override protected void done() {
                if (alTerminar != null) alTerminar.run();
                try {
                    R r = get();
                    if (ok != null) ok.accept(r);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    Throwable c = e.getCause();
                    JOptionPane.showMessageDialog(padre, error + ": " + (c.getMessage() == null ? c : c.getMessage()),
                            "Decasport ERP", JOptionPane.WARNING_MESSAGE);
                }
            }
        }.execute();
    }

    static <R> void enSegundoPlano(Component padre, String error, Tarea<R> tarea, Consumer<R> ok) {
        enSegundoPlano(padre, error, tarea, ok, null);
    }

    /** Selector de fecha que no deja bajar de {@code minimo} (null = sin mínimo). */
    static JSpinner fecha(LocalDate inicial, LocalDate minimo) {
        ZoneId z = ZoneId.systemDefault();
        LocalDate ini = minimo != null && inicial.isBefore(minimo) ? minimo : inicial;
        SpinnerDateModel m = new SpinnerDateModel(Date.from(ini.atStartOfDay(z).toInstant()),
                minimo == null ? null : Date.from(minimo.atStartOfDay(z).toInstant()), null,
                java.util.Calendar.DAY_OF_MONTH);
        JSpinner s = new JSpinner(m);
        s.setEditor(new JSpinner.DateEditor(s, "dd/MM/yyyy"));
        return s;
    }

    static LocalDate leerFecha(JSpinner s) {
        return ((Date) s.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    /** Fecha opcional escrita a mano (AAAA-MM-DD). Vacío = null. Lanza IllegalArgumentException si no vale. */
    static String fechaOpcional(String texto, String campo) {
        if (texto == null || texto.isBlank()) return null;
        try {
            return LocalDate.parse(texto.trim()).toString();
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(campo + ": usa el formato AAAA-MM-DD.");
        }
    }

    /** Muestra la fecha ISO de la API (2026-12-14T09:30:00.000Z) como 14/12/2026. */
    static String fechaCorta(String iso) {
        if (iso == null || iso.length() < 10) return iso == null ? "" : iso;
        return iso.substring(8, 10) + "/" + iso.substring(5, 7) + "/" + iso.substring(0, 4);
    }

    /** Caja de búsqueda que filtra todas las columnas de la tabla. */
    static JTextField buscador(JTable tabla) {
        @SuppressWarnings("unchecked")
        TableRowSorter<DefaultTableModel> orden = new TableRowSorter<>((DefaultTableModel) tabla.getModel());
        tabla.setRowSorter(orden);
        JTextField buscar = new JTextField(16);
        buscar.getDocument().addDocumentListener(new DocumentListener() {
            void filtrar() { orden.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(buscar.getText()))); }
            public void insertUpdate(DocumentEvent e) { filtrar(); }
            public void removeUpdate(DocumentEvent e) { filtrar(); }
            public void changedUpdate(DocumentEvent e) { filtrar(); }
        });
        return buscar;
    }

    /** Fila seleccionada traducida al índice del modelo, o -1 avisando al usuario. */
    static int seleccion(JTable tabla, String aviso) {
        int f = tabla.getSelectedRow();
        if (f < 0) {
            JOptionPane.showMessageDialog(tabla, aviso);
            return -1;
        }
        return tabla.convertRowIndexToModel(f);
    }

    static boolean confirmar(Component padre, String pregunta) {
        return JOptionPane.showConfirmDialog(padre, pregunta, "Decasport ERP",
                JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION;
    }

    static boolean dialogo(Component padre, String titulo, JComponent contenido) {
        return JOptionPane.showConfirmDialog(padre, contenido, titulo,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
    }

    /** Elemento de un desplegable: guarda el valor y muestra un texto. */
    record Opcion<T>(T valor, String texto) {
        @Override public String toString() { return texto; }
    }

    @SafeVarargs
    static <T> JComboBox<Opcion<T>> combo(java.util.List<Opcion<T>> opciones, T seleccionado, Opcion<T>... extra) {
        JComboBox<Opcion<T>> c = new JComboBox<>();
        for (Opcion<T> o : extra) c.addItem(o);
        for (Opcion<T> o : opciones) {
            c.addItem(o);
            if (o.valor().equals(seleccionado)) c.setSelectedItem(o);
        }
        return c;
    }

    @SuppressWarnings("unchecked")
    static <T> T valor(JComboBox<Opcion<T>> c) {
        Object o = c.getSelectedItem();
        return o == null ? null : ((Opcion<T>) o).valor();
    }
}
