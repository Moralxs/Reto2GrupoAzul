package interfaz;

import java.awt.*;
import java.awt.geom.Path2D;
import java.util.List;
import javax.swing.*;

/**
 * Barra de estados como la de las fichas de Odoo: flechas encadenadas con el estado actual resaltado.
 * Se dibuja con Java2D (gráfico vectorial), así se ve nítida a cualquier tamaño.
 */
class BarraEstados extends JComponent {
    private static final int PUNTA = 12;
    private List<String> estados = List.of();
    private String actual = "";

    BarraEstados() {
        setPreferredSize(new Dimension(10, 34));
        setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
    }

    void mostrar(List<String> todos, String estado) {
        estados = todos;
        actual = estado == null ? "" : estado;
        getAccessibleContext().setAccessibleName("Estado: " + actual);
        setToolTipText("Estado actual: " + actual);
        repaint();
    }

    @Override protected void paintComponent(Graphics g0) {
        if (estados.isEmpty()) return;
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        FontMetrics fm = g.getFontMetrics();
        int h = getHeight() - 2, x = getWidth();
        int indiceActual = estados.indexOf(actual);
        // Se pinta de derecha a izquierda, como Odoo, para que el último estado quede pegado al borde
        for (int i = estados.size() - 1; i >= 0; i--) {
            String texto = estados.get(i);
            int w = fm.stringWidth(texto) + 2 * PUNTA + 16;
            x -= w - PUNTA;
            Path2D flecha = new Path2D.Double();
            flecha.moveTo(x, 1);
            flecha.lineTo(x + w - PUNTA, 1);
            flecha.lineTo(x + w, 1 + h / 2.0);
            flecha.lineTo(x + w - PUNTA, 1 + h);
            flecha.lineTo(x, 1 + h);
            if (i > 0) flecha.lineTo(x + PUNTA, 1 + h / 2.0);
            flecha.closePath();
            boolean esActual = i == indiceActual;
            boolean pasado = indiceActual >= 0 && i < indiceActual;
            g.setColor(esActual ? UI.PRINCIPAL : Color.WHITE);
            g.fill(flecha);
            g.setColor(new Color(0xD0CCD0));
            g.draw(flecha);
            g.setColor(esActual ? Color.WHITE : pasado ? UI.PRINCIPAL : UI.GRIS);
            g.drawString(texto, x + PUNTA + 8, 1 + (h + fm.getAscent() - fm.getDescent()) / 2);
        }
        g.dispose();
    }

    /** JComponent no trae contexto de accesibilidad: sin esto, los lectores de pantalla no lo verían. */
    @Override public javax.accessibility.AccessibleContext getAccessibleContext() {
        if (accessibleContext == null) accessibleContext = new AccessibleJComponent() {
            @Override public javax.accessibility.AccessibleRole getAccessibleRole() {
                return javax.accessibility.AccessibleRole.LABEL;
            }
        };
        return accessibleContext;
    }
}
