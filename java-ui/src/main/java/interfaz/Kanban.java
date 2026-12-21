package interfaz;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;

/**
 * Vista kanban como la del CRM de Odoo: una columna por etapa y una tarjeta por registro.
 * Clic = seleccionar, doble clic = abrir, arrastrar a otra columna = cambiar de etapa.
 * Las tarjetas son JLabel con HTML: componentes ligeros que se reutilizan al repintar.
 */
class Kanban<T> extends JPanel implements Scrollable {
    private final List<String> columnas;
    private final Function<T, String> columna;
    private final Function<T, String> tarjetaHtml;
    private final Function<List<T>, String> cabecera;
    private T seleccionado;
    private JLabel tarjetaSeleccionada;

    /** Doble clic sobre una tarjeta. */
    Consumer<T> alAbrir = t -> {};
    /** Tarjeta soltada en otra columna: (registro, nueva columna). */
    BiConsumer<T, String> alMover = (t, c) -> {};

    Kanban(List<String> columnas, Function<T, String> columna, Function<T, String> tarjetaHtml,
           Function<List<T>, String> cabecera) {
        super(new GridLayout(1, columnas.size(), 10, 0));
        this.columnas = columnas;
        this.columna = columna;
        this.tarjetaHtml = tarjetaHtml;
        this.cabecera = cabecera;
        setOpaque(false);
    }

    T seleccionado() {
        return seleccionado;
    }

    void pintar(List<T> registros) {
        removeAll();
        seleccionado = null;
        for (String c : columnas) {
            List<T> deEsta = registros.stream().filter(r -> c.equals(columna.apply(r))).toList();
            JPanel lista = new JPanel();
            lista.setLayout(new BoxLayout(lista, BoxLayout.Y_AXIS));
            lista.setBackground(new Color(0xEDEBEE));
            lista.setBorder(new EmptyBorder(6, 6, 6, 6));
            lista.setName(c);
            for (T r : deEsta) {
                lista.add(tarjeta(r));
                lista.add(Box.createVerticalStrut(6));
            }
            JLabel titulo = new JLabel("<html><b>" + c + "</b><br><span style='color:#6b6b6b'>"
                    + cabecera.apply(deEsta) + "</span></html>");
            titulo.setBorder(new EmptyBorder(4, 6, 6, 6));
            JPanel col = new JPanel(new BorderLayout());
            col.setOpaque(false);
            col.add(titulo, BorderLayout.NORTH);
            JScrollPane scroll = new JScrollPane(lista);
            scroll.setBorder(null);
            scroll.getVerticalScrollBar().setUnitIncrement(16);
            scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
            col.add(scroll);
            col.setName(c);
            add(col);
        }
        revalidate();
        repaint();
    }

    private JLabel tarjeta(T r) {
        JLabel t = new JLabel("<html><div style='width:105px'>" + tarjetaHtml.apply(r) + "</div></html>");
        t.setOpaque(true);
        t.setBackground(Color.WHITE);
        t.setBorder(new CompoundBorder(new LineBorder(new Color(0xD8D4D8)), new EmptyBorder(8, 8, 8, 8)));
        t.setAlignmentX(LEFT_ALIGNMENT);
        t.setMaximumSize(new Dimension(Integer.MAX_VALUE, t.getPreferredSize().height));
        t.setFocusable(true);
        t.getAccessibleContext().setAccessibleName(tarjetaHtml.apply(r).replaceAll("<[^>]+>", " "));
        t.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        MouseAdapter raton = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                seleccionar(r, t);
            }

            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) alAbrir.accept(r);
            }

            @Override public void mouseDragged(MouseEvent e) {
                t.setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
            }

            @Override public void mouseReleased(MouseEvent e) {
                t.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                Point p = SwingUtilities.convertPoint(t, e.getPoint(), Kanban.this);
                Component destino = getComponentAt(p);
                if (destino != null && destino.getName() != null && !destino.getName().equals(columna.apply(r)))
                    alMover.accept(r, destino.getName());
            }
        };
        t.addMouseListener(raton);
        t.addMouseMotionListener(raton);
        // Teclado: Enter abre la tarjeta con el foco
        t.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent e) { seleccionar(r, t); }
        });
        t.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "abrir");
        t.getActionMap().put("abrir", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { alAbrir.accept(r); }
        });
        return t;
    }

    private void seleccionar(T r, JLabel t) {
        if (tarjetaSeleccionada != null)
            tarjetaSeleccionada.setBorder(new CompoundBorder(new LineBorder(new Color(0xD8D4D8)), new EmptyBorder(8, 8, 8, 8)));
        seleccionado = r;
        tarjetaSeleccionada = t;
        t.setBorder(new CompoundBorder(new LineBorder(UI.PRINCIPAL, 2), new EmptyBorder(7, 7, 7, 7)));
    }

    // Scrollable: el kanban se ajusta al ancho visible (las columnas se reparten el espacio) y solo hace scroll en vertical
    @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
    @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 16; }
    @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return r.height; }
    @Override public boolean getScrollableTracksViewportWidth() { return true; }
    @Override public boolean getScrollableTracksViewportHeight() { return true; }
}
