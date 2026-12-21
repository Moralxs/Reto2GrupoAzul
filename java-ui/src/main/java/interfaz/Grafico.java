package interfaz;

import java.awt.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import javax.swing.*;

/**
 * Gráfico de barras horizontales dibujado con Java2D (vectorial: se ve bien a cualquier tamaño).
 * Al cambiar los datos las barras crecen con una animación corta (javax.swing.Timer, en el hilo de Swing).
 */
class Grafico extends JComponent {
    record Barra(String etiqueta, BigDecimal valor) {}

    private final String titulo;
    private final Function<BigDecimal, String> formato;
    private List<Barra> barras = List.of();
    private float progreso = 1f;
    private final Timer animacion;

    Grafico(String titulo, Function<BigDecimal, String> formato) {
        this.titulo = titulo;
        this.formato = formato;
        setPreferredSize(new Dimension(300, 200));
        setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        animacion = new Timer(15, e -> {
            progreso = Math.min(1f, progreso + 0.06f);
            repaint();
            if (progreso >= 1f) ((Timer) e.getSource()).stop();
        });
    }

    void mostrar(List<Barra> datos) {
        barras = new ArrayList<>(datos);
        // Texto alternativo para lectores de pantalla
        StringBuilder alt = new StringBuilder(titulo + ": ");
        for (Barra b : barras) alt.append(b.etiqueta()).append(" ").append(formato.apply(b.valor())).append("; ");
        getAccessibleContext().setAccessibleDescription(alt.toString());
        setToolTipText("<html>" + alt.toString().replace("; ", "<br>") + "</html>");
        progreso = 0f;
        animacion.restart();
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, getWidth(), getHeight());
        g.setColor(Color.DARK_GRAY);
        g.setFont(getFont().deriveFont(Font.BOLD, 13f));
        g.drawString(titulo, 12, 20);
        g.setFont(getFont());
        FontMetrics fm = g.getFontMetrics();
        if (barras.isEmpty()) {
            g.setColor(UI.GRIS);
            g.drawString("Sin datos", 12, 44);
            g.dispose();
            return;
        }
        int etiquetaAncho = Math.min(160, barras.stream().mapToInt(b -> fm.stringWidth(b.etiqueta())).max().orElse(60) + 8);
        BigDecimal max = barras.stream().map(Barra::valor).max(BigDecimal::compareTo).orElse(BigDecimal.ONE);
        if (max.signum() == 0) max = BigDecimal.ONE;
        int arriba = 32, alto = Math.max(14, Math.min(26, (getHeight() - arriba - 8) / barras.size() - 6));
        int anchoBarras = getWidth() - etiquetaAncho - 100;
        for (int i = 0; i < barras.size(); i++) {
            Barra b = barras.get(i);
            int y = arriba + i * (alto + 6);
            g.setColor(Color.DARK_GRAY);
            String et = recortar(b.etiqueta(), fm, etiquetaAncho - 8);
            g.drawString(et, 12, y + alto / 2 + fm.getAscent() / 2 - 2);
            int w = (int) (anchoBarras * b.valor().doubleValue() / max.doubleValue() * progreso);
            g.setColor(new Color(UI.PRINCIPAL.getRed(), UI.PRINCIPAL.getGreen(), UI.PRINCIPAL.getBlue(), 200));
            g.fillRoundRect(12 + etiquetaAncho, y, Math.max(w, 2), alto, 6, 6);
            g.setColor(Color.DARK_GRAY);
            g.drawString(formato.apply(b.valor()), 18 + etiquetaAncho + w, y + alto / 2 + fm.getAscent() / 2 - 2);
        }
        g.dispose();
    }

    private static String recortar(String s, FontMetrics fm, int max) {
        if (fm.stringWidth(s) <= max) return s;
        while (s.length() > 1 && fm.stringWidth(s + "…") > max) s = s.substring(0, s.length() - 1);
        return s + "…";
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
