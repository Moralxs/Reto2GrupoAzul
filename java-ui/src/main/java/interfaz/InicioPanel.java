package interfaz;

import api.ApiClient;
import erp.Erp;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import javax.swing.*;
import modelo.*;
import util.Dinero;

/** Resumen: datos de la API (ventas, pedidos, stock) y del ciclo comercial local (oportunidades, seguimiento). */
class InicioPanel extends JPanel implements Recargable {
    private final JLabel[] tarjetas = new JLabel[6];
    private final JTextArea avisos = new JTextArea();

    InicioPanel() {
        super(new BorderLayout());
        JPanel rejilla = new JPanel(new GridLayout(2, 3, 12, 12));
        rejilla.setOpaque(false);
        for (int i = 0; i < tarjetas.length; i++) {
            tarjetas[i] = new JLabel("…", SwingConstants.CENTER);
            tarjetas[i].setOpaque(true);
            tarjetas[i].setBackground(Color.WHITE);
            tarjetas[i].setPreferredSize(new Dimension(0, 110));
            rejilla.add(tarjetas[i]);
        }
        avisos.setEditable(false);
        JPanel c = new JPanel(new BorderLayout(0, 12));
        c.setOpaque(false);
        c.add(rejilla, BorderLayout.NORTH);
        c.add(new JScrollPane(avisos));
        JButton actualizar = UI.boton("Actualizar", false);
        actualizar.addActionListener(e -> recargar());
        add(UI.pagina("Inicio", c, actualizar));
        recargar();
    }

    private static void tarjeta(JLabel l, String titulo, String valor) {
        l.setText("<html><center>" + titulo + "<br><h1>" + valor + "</h1></center></html>");
    }

    @Override public void recargar() {
        // Lo local se pinta aunque la API esté apagada
        UI.enSegundoPlano(this, "No se pudo leer el ciclo comercial",
                () -> new Object[]{Erp.OPORTUNIDADES.todos(), Erp.PRESUPUESTOS.todos(), Erp.pendientesHoy()},
                this::pintarLocal);
        new SwingWorker<Object[], Void>() {
            @Override protected Object[] doInBackground() throws Exception {
                var api = new ApiClient();
                return new Object[]{api.listarVentas(), api.listarProductos()};
            }

            @Override @SuppressWarnings("unchecked") protected void done() {
                try {
                    Object[] r = get();
                    pintarApi((List<Venta>) r[0], (List<Producto>) r[1]);
                } catch (Exception e) {
                    for (int i = 0; i < 3; i++) tarjeta(tarjetas[i], new String[]{"Ventas del mes", "Pedidos en curso",
                            "Productos con poco stock"}[i], "sin API");
                }
            }
        }.execute();
    }

    private void pintarApi(List<Venta> ventas, List<Producto> productos) {
        String mes = LocalDate.now().toString().substring(0, 7);
        BigDecimal delMes = ventas.stream()
                .filter(v -> v.fecha() != null && v.fecha().startsWith(mes) && !"ANULADA".equals(v.estado()))
                .map(Venta::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        long enCurso = ventas.stream().filter(v -> !v.cerrada()).count();
        List<Producto> bajos = productos.stream().filter(p -> p.stockActual() <= p.stockMinimo()).toList();
        tarjeta(tarjetas[0], "Ventas del mes", Dinero.formatear(delMes));
        tarjeta(tarjetas[1], "Pedidos en curso", String.valueOf(enCurso));
        tarjeta(tarjetas[2], "Productos con poco stock", String.valueOf(bajos.size()));
        StringBuilder sb = new StringBuilder(avisos.getText().split("\n--- Stock")[0]);
        if (!bajos.isEmpty()) {
            sb.append("\n--- Stock por debajo del mínimo ---\n");
            for (Producto p : bajos)
                sb.append(p.sku()).append("  ").append(p.nombre()).append(": ").append(p.stockActual())
                        .append(" (mínimo ").append(p.stockMinimo()).append(")\n");
        }
        avisos.setText(sb.toString());
    }

    @SuppressWarnings("unchecked")
    private void pintarLocal(Object[] r) {
        List<Oportunidad> ops = (List<Oportunidad>) r[0];
        List<Presupuesto> pres = (List<Presupuesto>) r[1];
        List<Seguimiento> hoy = (List<Seguimiento>) r[2];
        BigDecimal ponderado = ops.stream().filter(Oportunidad::abierta).map(OportunidadesPanel::ponderado)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long abiertas = ops.stream().filter(Oportunidad::abierta).count();
        long enviados = pres.stream().filter(p -> "ENVIADO".equals(p.estado())).count();
        tarjeta(tarjetas[3], "Oportunidades abiertas", abiertas + " · " + Dinero.formatear(ponderado));
        tarjeta(tarjetas[4], "Presupuestos esperando respuesta", String.valueOf(enviados));
        tarjeta(tarjetas[5], "Seguimientos para hoy", String.valueOf(hoy.size()));
        StringBuilder sb = new StringBuilder("--- Próximas acciones (hoy o vencidas) ---\n");
        if (hoy.isEmpty()) sb.append("Nada pendiente.\n");
        for (Seguimiento s : hoy)
            sb.append(UI.fechaCorta(s.fechaProxima())).append("  ").append(s.proximaAccion())
                    .append(s.oportunidadId() == null ? "" : "  (oportunidad " + s.oportunidadId() + ")").append('\n');
        String stock = avisos.getText().contains("--- Stock") ? avisos.getText().substring(avisos.getText().indexOf("\n--- Stock")) : "";
        avisos.setText(sb + stock);
    }
}
