package interfaz;

import api.ApiClient;
import erp.Erp;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import modelo.*;
import util.Dinero;
import util.Empresa;
import util.Sesion;

/**
 * Bienvenida y cuadro de mando: datos corporativos, indicadores, gráficos y avisos.
 * Lo de la API (ventas, stock) y lo local (oportunidades, seguimiento) se cargan por separado:
 * si la API está apagada, lo local se sigue viendo.
 */
class InicioPanel extends JPanel implements Recargable {
    private final JLabel[] tarjetas = new JLabel[6];
    private final Grafico embudo = new Grafico("Embudo: oportunidades abiertas por etapa", Dinero::formatear);
    private final Grafico ventasMes = new Grafico("Ventas de los últimos 6 meses", Dinero::formatear);
    private final JTextArea avisos = new JTextArea(5, 20);
    private final JLabel empresa = new JLabel();
    private String avisosLocales = "", avisosApi = "";

    InicioPanel() {
        super(new BorderLayout());
        JPanel bienvenida = new JPanel(new BorderLayout(16, 0));
        bienvenida.setBackground(Color.WHITE);
        bienvenida.setBorder(new EmptyBorder(8, 12, 8, 12));
        ImageIcon logo = UI.logo(180);
        if (logo != null) bienvenida.add(new JLabel(logo), BorderLayout.WEST);
        bienvenida.add(empresa);

        JPanel rejilla = new JPanel(new GridLayout(1, 6, 10, 0));
        rejilla.setOpaque(false);
        for (int i = 0; i < tarjetas.length; i++) {
            tarjetas[i] = new JLabel("…", SwingConstants.CENTER);
            tarjetas[i].setOpaque(true);
            tarjetas[i].setBackground(Color.WHITE);
            tarjetas[i].setPreferredSize(new Dimension(0, 86));
            rejilla.add(tarjetas[i]);
        }
        JPanel graficos = new JPanel(new GridLayout(1, 2, 10, 0));
        graficos.setOpaque(false);
        graficos.add(embudo);
        graficos.add(ventasMes);
        avisos.setEditable(false);
        avisos.getAccessibleContext().setAccessibleName("Avisos");

        JPanel arriba = new JPanel(new BorderLayout(0, 10));
        arriba.setOpaque(false);
        arriba.add(bienvenida, BorderLayout.NORTH);
        arriba.add(rejilla);
        JPanel c = new JPanel(new BorderLayout(0, 10));
        c.setOpaque(false);
        c.add(arriba, BorderLayout.NORTH);
        c.add(graficos);
        c.add(new JScrollPane(avisos), BorderLayout.SOUTH);
        JButton actualizar = UI.boton("Actualizar", false);
        UI.ayuda(actualizar, "Volver a calcular los indicadores (F5)", 'A');
        actualizar.addActionListener(e -> recargar());
        UI.atajo(this, "F5", this::recargar);
        add(UI.pagina("Hola, " + Sesion.usuario(), c, actualizar));
        recargar();
    }

    private static void tarjeta(JLabel l, String titulo, String valor) {
        l.setText("<html><center><span style='color:#6b6b6b'>" + titulo + "</span><br><b style='font-size:16px'>"
                + valor + "</b></center></html>");
        l.getAccessibleContext().setAccessibleName(titulo + ": " + valor);
    }

    @Override public void recargar() {
        empresa.setText("<html><b style='font-size:15px'>" + Empresa.nombre() + "</b> · Delegación de " + Empresa.delegacion()
                + "<br>" + Empresa.direccion() + "<br>Tel. " + Empresa.telefono() + " · " + Empresa.email()
                + " · CIF " + Empresa.cif() + "</html>");
        long yo = Sesion.usuarioId();
        boolean todo = Sesion.veTodo();
        UI.enSegundoPlano(this, "No se pudo leer el ciclo comercial",
                () -> new Object[]{Erp.OPORTUNIDADES.todos(), Erp.PRESUPUESTOS.todos(), Erp.pendientesHoy()},
                r -> pintarLocal(r, yo, todo));
        new SwingWorker<Object[], Void>() {
            @Override protected Object[] doInBackground() throws Exception {
                var api = new ApiClient();
                return new Object[]{api.listarVentas(), api.listarProductos()};
            }

            @Override @SuppressWarnings("unchecked") protected void done() {
                try {
                    Object[] r = get();
                    List<Venta> ventas = ((List<Venta>) r[0]).stream().filter(v -> todo || v.usuarioId() == yo).toList();
                    pintarApi(ventas, (List<Producto>) r[1]);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (Exception e) {
                    for (int i = 0; i < 3; i++)
                        tarjeta(tarjetas[i], new String[]{"Ventas del mes", "Pedidos en curso", "Poco stock"}[i], "sin API");
                    ventasMes.mostrar(List.of());
                    avisosApi = "\n⚠ La API no responde: revisa Configuración > Conexión.";
                    pintarAvisos();
                }
            }
        }.execute();
    }

    private void pintarApi(List<Venta> ventas, List<Producto> productos) {
        String mes = LocalDate.now().toString().substring(0, 7);
        List<Venta> validas = ventas.stream().filter(v -> !"ANULADA".equals(v.estado()) && v.fecha() != null).toList();
        BigDecimal delMes = validas.stream().filter(v -> v.fecha().startsWith(mes))
                .map(Venta::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        long enCurso = ventas.stream().filter(v -> !v.cerrada()).count();
        List<Producto> bajos = productos.stream().filter(p -> p.stockActual() <= p.stockMinimo()).toList();
        tarjeta(tarjetas[0], "Ventas del mes", Dinero.formatear(delMes));
        tarjeta(tarjetas[1], "Pedidos en curso", String.valueOf(enCurso));
        tarjeta(tarjetas[2], "Poco stock", String.valueOf(bajos.size()));
        List<Grafico.Barra> meses = new ArrayList<>();
        for (int i = 5; i >= 0; i--) {
            String m = LocalDate.now().minusMonths(i).toString().substring(0, 7);
            BigDecimal t = validas.stream().filter(v -> v.fecha().startsWith(m)).map(Venta::total)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            meses.add(new Grafico.Barra(m.substring(5) + "/" + m.substring(0, 4), t));
        }
        ventasMes.mostrar(meses);
        StringBuilder sb = new StringBuilder();
        if (!bajos.isEmpty()) {
            sb.append("\nStock por debajo del mínimo:\n");
            for (Producto p : bajos)
                sb.append("  ").append(p.sku()).append(" ").append(p.nombre()).append(": ").append(p.stockActual())
                        .append(" (mínimo ").append(p.stockMinimo()).append(")\n");
        }
        avisosApi = sb.toString();
        pintarAvisos();
    }

    @SuppressWarnings("unchecked")
    private void pintarLocal(Object[] r, long yo, boolean todo) {
        List<Oportunidad> ops = ((List<Oportunidad>) r[0]).stream().filter(o -> todo || o.usuarioId() == yo).toList();
        List<Presupuesto> pres = ((List<Presupuesto>) r[1]).stream().filter(p -> todo || p.usuarioId() == yo).toList();
        List<Seguimiento> hoy = ((List<Seguimiento>) r[2]).stream()
                .filter(s -> todo || Sesion.usuario().equals(s.usuario())).toList();
        List<Oportunidad> abiertas = ops.stream().filter(Oportunidad::abierta).toList();
        BigDecimal ponderado = abiertas.stream().map(OportunidadesPanel::ponderado).reduce(BigDecimal.ZERO, BigDecimal::add);
        long enviados = pres.stream().filter(p -> "ENVIADO".equals(p.estado())).count();
        tarjeta(tarjetas[3], "Previsión ponderada", Dinero.formatear(ponderado));
        tarjeta(tarjetas[4], "Presupuestos enviados", String.valueOf(enviados));
        tarjeta(tarjetas[5], "Seguimientos hoy", String.valueOf(hoy.size()));
        embudo.mostrar(Oportunidad.ETAPAS.stream().filter(e -> !e.equals("GANADA") && !e.equals("PERDIDA"))
                .map(e -> new Grafico.Barra(e, abiertas.stream().filter(o -> e.equals(o.etapa()))
                        .map(Oportunidad::importeEstimado).reduce(BigDecimal.ZERO, BigDecimal::add))).toList());
        StringBuilder sb = new StringBuilder("Próximas acciones (hoy o vencidas):\n");
        if (hoy.isEmpty()) sb.append("  Nada pendiente.\n");
        for (Seguimiento s : hoy)
            sb.append("  ").append(UI.fechaCorta(s.fechaProxima())).append("  ").append(s.proximaAccion())
                    .append(s.oportunidadId() == null ? "" : "  (oportunidad " + s.oportunidadId() + ")").append('\n');
        avisosLocales = sb.toString();
        pintarAvisos();
    }

    private void pintarAvisos() {
        avisos.setText(avisosLocales + avisosApi);
        avisos.setCaretPosition(0);
    }
}
