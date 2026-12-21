package interfaz;

import api.ApiClient;
import erp.Erp;
import java.awt.*;
import java.io.File;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import java.util.function.Function;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import modelo.*;
import util.Dinero;
import util.Empresa;
import util.Sesion;

/**
 * Informes de ventas (de la API) y del ciclo comercial (locales), entre dos fechas,
 * con gráfico y exportación a CSV (Excel) y HTML. Los pedidos ANULADOS no cuentan.
 */
class InformesPanel extends JPanel implements Recargable {
    private static final String[] TIPOS = {"Ventas por comercial", "Ventas por cliente", "Ventas por producto",
            "Ventas por mes", "Embudo de oportunidades", "Presupuestos por estado"};

    private final JComboBox<String> tipo = new JComboBox<>(TIPOS);
    private final JSpinner desde = UI.fecha(LocalDate.now().withDayOfYear(1), null);
    private final JSpinner hasta = UI.fecha(LocalDate.now(), null);
    private final DefaultTableModel modelo = UI.modelo(new String[]{"Concepto", "Nº", "Unidades", "Importe"}, new Object[0][]);
    private final JTable tabla = UI.tabla(modelo);
    private final Grafico grafico = new Grafico("Importe", Dinero::formatear);
    private final JLabel pie = new JLabel(" ");
    private List<Fila> filas = List.of();

    /** Una fila del informe. */
    record Fila(String concepto, int numero, int unidades, BigDecimal importe) {}

    InformesPanel() {
        super(new BorderLayout());
        JButton generar = UI.boton("Generar", true);
        JButton csv = UI.boton("Exportar CSV", false);
        JButton html = UI.boton("Exportar HTML", false);
        UI.ayuda(generar, "Calcular el informe con las fechas elegidas", 'G');
        UI.ayuda(csv, "Guardar como CSV (se abre con Excel)", 'C');
        UI.ayuda(html, "Guardar como página HTML para imprimir", 'H');
        generar.addActionListener(e -> recargar());
        tipo.addActionListener(e -> recargar());
        csv.addActionListener(e -> exportar("csv"));
        html.addActionListener(e -> exportar("html"));
        tipo.getAccessibleContext().setAccessibleName("Tipo de informe");

        JSplitPane division = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, new JScrollPane(tabla), grafico);
        division.setResizeWeight(0.55);
        division.setBorder(null);
        JPanel centro = new JPanel(new BorderLayout(0, 8));
        centro.setOpaque(false);
        centro.add(UI.fila(FlowLayout.LEFT, new JLabel("Informe"), tipo, new JLabel("Desde"), desde,
                new JLabel("Hasta"), hasta), BorderLayout.NORTH);
        centro.add(division);
        centro.add(pie, BorderLayout.SOUTH);
        add(UI.pagina("Informes", centro, generar, csv, html));
        recargar();
    }

    @Override public void recargar() {
        String t = (String) tipo.getSelectedItem();
        LocalDate d = UI.leerFecha(desde), h = UI.leerFecha(hasta);
        if (d.isAfter(h)) {
            JOptionPane.showMessageDialog(this, "La fecha «desde» es posterior a «hasta».");
            return;
        }
        UI.enSegundoPlano(this, "No se pudo generar el informe", () -> calcular(t, d.toString(), h.toString()), f -> {
            filas = f;
            modelo.setRowCount(0);
            BigDecimal total = BigDecimal.ZERO;
            int n = 0, u = 0;
            for (Fila x : f) {
                modelo.addRow(new Object[]{x.concepto(), x.numero(), x.unidades(), Dinero.formatear(x.importe())});
                total = total.add(x.importe());
                n += x.numero();
                u += x.unidades();
            }
            pie.setText("Total: " + n + " documentos · " + u + " unidades · " + Dinero.formatear(total)
                    + (Sesion.veTodo() ? "" : "   (solo tus datos)"));
            grafico.mostrar(f.stream().limit(12).map(x -> new Grafico.Barra(x.concepto(), x.importe())).toList());
        });
    }

    /** Hace el cálculo (en segundo plano). Un comercial solo ve sus ventas. */
    private List<Fila> calcular(String t, String d, String h) throws Exception {
        long yo = Sesion.usuarioId();
        boolean todo = Sesion.veTodo();
        if (t.startsWith("Embudo")) {
            List<Oportunidad> ops = Erp.OPORTUNIDADES.todos().stream()
                    .filter(o -> todo || o.usuarioId() == yo)
                    .filter(o -> o.fechaCreacion() != null && entre(o.fechaCreacion(), d, h)).toList();
            List<Fila> r = new ArrayList<>();
            for (String e : Oportunidad.ETAPAS) {
                List<Oportunidad> deEsta = ops.stream().filter(o -> e.equals(o.etapa())).toList();
                r.add(new Fila(e, deEsta.size(), 0, deEsta.stream().map(Oportunidad::importeEstimado)
                        .reduce(BigDecimal.ZERO, BigDecimal::add)));
            }
            return r;
        }
        if (t.startsWith("Presupuestos")) {
            List<Presupuesto> ps = Erp.PRESUPUESTOS.todos().stream()
                    .filter(p -> todo || p.usuarioId() == yo).filter(p -> entre(p.fecha(), d, h)).toList();
            List<Fila> r = new ArrayList<>();
            for (String e : Presupuesto.ESTADOS) {
                List<Presupuesto> deEste = ps.stream().filter(p -> e.equals(p.estado())).toList();
                r.add(new Fila(e, deEste.size(), deEste.stream().mapToInt(p -> p.lineas().stream().mapToInt(LineaPresupuesto::cantidad).sum()).sum(),
                        deEste.stream().map(Presupuesto::total).reduce(BigDecimal.ZERO, BigDecimal::add)));
            }
            return r;
        }
        var api = new ApiClient();
        List<Venta> ventas = api.listarVentas().stream()
                .filter(v -> !"ANULADA".equals(v.estado()))
                .filter(v -> todo || v.usuarioId() == yo)
                .filter(v -> v.fecha() != null && entre(v.fecha(), d, h)).toList();
        if (t.endsWith("producto")) {
            Map<Long, String> nombres = new HashMap<>();
            for (Producto p : api.listarProductos()) nombres.put(p.id(), p.sku() + " " + p.nombre());
            Map<String, Fila> acum = new TreeMap<>();
            for (Venta v : ventas)
                for (LineaVenta l : v.lineas() == null ? List.<LineaVenta>of() : v.lineas()) {
                    String k = nombres.getOrDefault(l.productoId(), "Producto " + l.productoId());
                    Fila a = acum.getOrDefault(k, new Fila(k, 0, 0, BigDecimal.ZERO));
                    acum.put(k, new Fila(k, a.numero() + 1, a.unidades() + l.cantidad(), a.importe().add(l.subtotal())));
                }
            return ordenar(acum.values());
        }
        Function<Venta, String> clave;
        if (t.endsWith("comercial")) clave = v -> Comerciales.nombre(v.usuarioId());
        else if (t.endsWith("mes")) clave = v -> v.fecha().substring(0, 7);
        else {
            Map<Long, String> clientes = new HashMap<>();
            for (Cliente c : api.listarClientes()) clientes.put(c.id(), c.razonSocial());
            clave = v -> clientes.getOrDefault(v.clienteId(), "Cliente " + v.clienteId());
        }
        Map<String, Fila> acum = new TreeMap<>();
        for (Venta v : ventas) {
            String k = clave.apply(v);
            int unidades = v.lineas() == null ? 0 : v.lineas().stream().mapToInt(LineaVenta::cantidad).sum();
            Fila a = acum.getOrDefault(k, new Fila(k, 0, 0, BigDecimal.ZERO));
            acum.put(k, new Fila(k, a.numero() + 1, a.unidades() + unidades, a.importe().add(v.total())));
        }
        // Por mes se deja en orden cronológico; el resto, de mayor a menor importe
        return t.endsWith("mes") ? new ArrayList<>(acum.values()) : ordenar(acum.values());
    }

    private static List<Fila> ordenar(Collection<Fila> f) {
        return f.stream().sorted(Comparator.comparing(Fila::importe).reversed()).toList();
    }

    /** Compara solo la parte AAAA-MM-DD de la fecha. */
    private static boolean entre(String fecha, String d, String h) {
        String f = fecha.length() >= 10 ? fecha.substring(0, 10) : fecha;
        return f.compareTo(d) >= 0 && f.compareTo(h) <= 0;
    }

    private void exportar(String formato) {
        if (filas.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Genera primero el informe.");
            return;
        }
        String t = (String) tipo.getSelectedItem();
        JFileChooser s = new JFileChooser();
        s.setSelectedFile(new File(t.toLowerCase().replace(' ', '-') + "." + formato));
        if (s.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path destino = s.getSelectedFile().toPath();
        String rango = UI.fechaCorta(UI.leerFecha(desde).toString()) + " - " + UI.fechaCorta(UI.leerFecha(hasta).toString());
        List<Fila> copia = filas;
        UI.enSegundoPlano(this, "No se pudo exportar", () -> {
            if (formato.equals("csv")) {
                // Separador ; e importes con coma: así Excel en español lo abre bien. BOM para los acentos.
                StringBuilder sb = new StringBuilder("\uFEFFConcepto;Nº;Unidades;Importe\n");
                for (Fila f : copia)
                    sb.append(f.concepto().replace(";", ",")).append(';').append(f.numero()).append(';')
                            .append(f.unidades()).append(';').append(f.importe().toPlainString().replace('.', ',')).append('\n');
                Files.writeString(destino, sb, StandardCharsets.UTF_8);
            } else {
                StringBuilder h = new StringBuilder("<!DOCTYPE html><html lang=\"es\"><head><meta charset=\"UTF-8\"><title>")
                        .append(t).append("</title><style>body{font-family:sans-serif;max-width:900px;margin:auto}h1{color:#714B67}"
                                + "table{border-collapse:collapse;width:100%}td,th{border-bottom:1px solid #ddd;padding:6px 10px;text-align:left}"
                                + ".n{text-align:right}.b{background:#714B67;height:12px;display:inline-block}</style></head><body>")
                        .append("<h1>").append(esc(Empresa.nombre())).append(" · ").append(esc(t)).append("</h1><p>")
                        .append(rango).append(" · generado por ").append(esc(Sesion.usuario())).append(" el ")
                        .append(UI.fechaCorta(LocalDate.now().toString())).append("</p><table><tr><th>Concepto</th><th class=n>Nº</th>"
                                + "<th class=n>Unidades</th><th class=n>Importe</th><th></th></tr>");
                BigDecimal max = copia.stream().map(Fila::importe).max(BigDecimal::compareTo).orElse(BigDecimal.ONE);
                for (Fila f : copia) {
                    int ancho = max.signum() == 0 ? 0 : (int) (200 * f.importe().doubleValue() / max.doubleValue());
                    h.append("<tr><td>").append(esc(f.concepto())).append("</td><td class=n>").append(f.numero())
                            .append("</td><td class=n>").append(f.unidades()).append("</td><td class=n>")
                            .append(Dinero.formatear(f.importe())).append("</td><td><span class=b style=\"width:")
                            .append(ancho).append("px\"></span></td></tr>");
                }
                Files.writeString(destino, h.append("</table></body></html>"), StandardCharsets.UTF_8);
            }
            Sesion.anotar("Informe «" + t + "» exportado a " + formato.toUpperCase());
            return null;
        }, r -> JOptionPane.showMessageDialog(this, "Informe exportado a " + destino.getFileName() + "."));
    }

    private static String esc(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
