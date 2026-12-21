package interfaz;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.Function;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/**
 * Listado con buscador y ficha de alta/edición/baja conectado a la API.
 * Todas las llamadas van en un SwingWorker para no bloquear la ventana.
 */
class CrudPanel<T> extends JPanel {
    interface Llamada<R> { R hacer() throws Exception; }
    /** original == null significa alta; si no, edición de ese registro. */
    interface Guardar<T> { void hacer(T original, String[] valores) throws Exception; }
    interface Borrar<T> { void hacer(T registro) throws Exception; }

    private final String titulo;
    private final String[] campos;
    private final Llamada<List<T>> cargar;
    private final Function<T, Object[]> fila;
    private final Function<T, String[]> aCampos;
    private final Guardar<T> guardar;
    private final Borrar<T> borrar;

    private final List<T> registros = new ArrayList<>();
    private final DefaultTableModel modelo;
    private final JTable tabla;
    private final JButton[] botones;

    /**
     * @param columnas columnas de la tabla
     * @param fila     convierte un registro en una fila de la tabla
     * @param campos   etiquetas del formulario
     * @param aCampos  valores iniciales del formulario al editar
     */
    CrudPanel(String titulo, String[] columnas, Llamada<List<T>> cargar, Function<T, Object[]> fila,
              String[] campos, Function<T, String[]> aCampos, Guardar<T> guardar, Borrar<T> borrar) {
        super(new BorderLayout());
        this.titulo = titulo;
        this.campos = campos;
        this.cargar = cargar;
        this.fila = fila;
        this.aCampos = aCampos;
        this.guardar = guardar;
        this.borrar = borrar;

        modelo = UI.modelo(columnas, new Object[0][]);
        tabla = UI.tabla(modelo);
        TableRowSorter<DefaultTableModel> orden = new TableRowSorter<>(modelo);
        tabla.setRowSorter(orden);

        JTextField buscar = new JTextField(18);
        buscar.getDocument().addDocumentListener(new DocumentListener() {
            void filtrar() { orden.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(buscar.getText()))); }
            public void insertUpdate(DocumentEvent e) { filtrar(); }
            public void removeUpdate(DocumentEvent e) { filtrar(); }
            public void changedUpdate(DocumentEvent e) { filtrar(); }
        });

        JButton actualizar = UI.boton("Actualizar", false);
        JButton nuevo = UI.boton("Nuevo", true);
        JButton editar = UI.boton("Editar", false);
        JButton eliminar = UI.boton("Eliminar", false);
        botones = new JButton[]{actualizar, nuevo, editar, eliminar};
        UI.ayuda(actualizar, "Volver a cargar desde la API (F5)", 'A');
        UI.ayuda(nuevo, "Dar de alta (Ctrl+N)", 'N');
        UI.ayuda(editar, "Editar el seleccionado (doble clic o Enter)", 'E');
        UI.ayuda(eliminar, "Borrar el seleccionado", 'L');
        eliminar.setVisible(util.Sesion.puede(erp.Usuarios.Permiso.BORRAR));   // borrar: solo administración
        UI.alDobleClic(tabla, () -> seleccionado(this::ficha));
        UI.atajo(this, "ctrl N", () -> ficha(null));
        UI.atajo(this, "F5", this::recargar);
        actualizar.addActionListener(e -> recargar());
        nuevo.addActionListener(e -> ficha(null));
        editar.addActionListener(e -> seleccionado(this::ficha));
        eliminar.addActionListener(e -> seleccionado(this::eliminar));

        add(UI.pagina(titulo, new JScrollPane(tabla),
                new JLabel("Buscar"), buscar, actualizar, nuevo, editar, eliminar));
        recargar();
    }

    private void seleccionado(java.util.function.Consumer<T> accion) {
        int f = tabla.getSelectedRow();
        if (f < 0) {
            JOptionPane.showMessageDialog(this, "Selecciona una fila.");
            return;
        }
        accion.accept(registros.get(tabla.convertRowIndexToModel(f)));
    }

    private void ficha(T original) {
        String[] iniciales = original == null ? new String[campos.length] : aCampos.apply(original);
        JTextField[] entradas = new JTextField[campos.length];
        for (int i = 0; i < campos.length; i++)
            entradas[i] = new JTextField(iniciales[i] == null ? "" : iniciales[i], 24);
        int r = JOptionPane.showConfirmDialog(this, UI.formulario(campos, entradas),
                titulo + (original == null ? " - Alta" : " - Edición"),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (r != JOptionPane.OK_OPTION) return;
        String[] valores = new String[campos.length];
        for (int i = 0; i < campos.length; i++) valores[i] = entradas[i].getText().trim();
        ejecutar("No se pudo guardar", () -> { guardar.hacer(original, valores); return null; });
    }

    private void eliminar(T registro) {
        int r = JOptionPane.showConfirmDialog(this, "¿Eliminar el registro seleccionado?",
                titulo, JOptionPane.OK_CANCEL_OPTION);
        if (r != JOptionPane.OK_OPTION) return;
        ejecutar("No se pudo eliminar", () -> { borrar.hacer(registro); return null; });
    }

    /** Ejecuta una operación de escritura y, si sale bien, recarga el listado. */
    private void ejecutar(String error, Llamada<Void> operacion) {
        activar(false);
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws Exception { return operacion.hacer(); }

            @Override protected void done() {
                try {
                    get();
                    recargar();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    activar(true);
                    JOptionPane.showMessageDialog(CrudPanel.this, error + ": " + e.getCause().getMessage());
                }
            }
        }.execute();
    }

    void recargar() {
        activar(false);
        new SwingWorker<List<T>, Void>() {
            @Override protected List<T> doInBackground() throws Exception { return cargar.hacer(); }

            @Override protected void done() {
                activar(true);
                try {
                    registros.clear();
                    registros.addAll(get());
                    modelo.setRowCount(0);
                    for (T t : registros) modelo.addRow(fila.apply(t));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    JOptionPane.showMessageDialog(CrudPanel.this,
                            "No se pudieron cargar los " + titulo.toLowerCase() + ": " + e.getCause().getMessage());
                }
            }
        }.execute();
    }

    private void activar(boolean si) {
        for (JButton b : botones) b.setEnabled(si);
    }
}
