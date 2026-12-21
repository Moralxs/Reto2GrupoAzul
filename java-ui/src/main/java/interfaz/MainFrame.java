package interfaz;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import util.Sesion;

class MainFrame extends JFrame {
    private final CardLayout cartas = new CardLayout();
    private final JPanel centro = new JPanel(cartas);
    private final JPanel menu = new JPanel(new GridLayout(0, 1, 0, 4));

    MainFrame() {
        super("Decasport ERP - " + Sesion.usuario());
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        menu.setBackground(UI.PRINCIPAL);
        menu.setBorder(new EmptyBorder(12, 8, 12, 8));

        OportunidadesPanel oportunidades = new OportunidadesPanel();
        PresupuestosPanel presupuestos = new PresupuestosPanel();
        SeguimientoPanel seguimiento = new SeguimientoPanel();
        PedidosPanel pedidos = new PedidosPanel();

        // Saltos entre pantallas del ciclo comercial
        oportunidades.alPresupuestar = o -> { mostrar("Presupuestos"); presupuestos.nuevoDesde(o); };
        oportunidades.alVerSeguimiento = o -> { mostrar("Seguimiento"); seguimiento.filtrar(o.id()); };
        presupuestos.alVerSeguimiento = id -> { mostrar("Seguimiento"); seguimiento.filtrar(id); };
        presupuestos.alCrearPedido = pedidos::recargar;

        seccion("Ventas");
        anadir("Inicio", Paginas.inicio());
        anadir("Oportunidades", oportunidades);
        anadir("Presupuestos", presupuestos);
        anadir("Seguimiento", seguimiento);
        anadir("Pedidos", pedidos);
        anadir("Agenda", new AgendaPanel());
        seccion("Datos");
        anadir("Clientes", Modulos.clientes());
        anadir("Partners", Modulos.partners());
        anadir("Productos", new ProductosPanel());
        anadir("Inventario", new InventarioPanel());
        anadir("Comerciales", new ModuloPanel("Comerciales", Comerciales.COLUMNAS, Comerciales.filas()));
        seccion("Sistema");
        anadir("Informes", Paginas.informes());
        anadir("Actividad", Paginas.actividad());
        anadir("Configuración", Paginas.configuracion());

        JPanel lateral = new JPanel(new BorderLayout());
        lateral.setBackground(UI.PRINCIPAL);
        lateral.add(menu, BorderLayout.NORTH);
        lateral.setPreferredSize(new Dimension(190, 0));
        add(new JScrollPane(lateral, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER), BorderLayout.WEST);
        add(centro);
        setSize(1200, 760);
        setMinimumSize(new Dimension(900, 600));
        setLocationRelativeTo(null);
    }

    private void seccion(String texto) {
        JLabel l = new JLabel(texto.toUpperCase());
        l.setForeground(new Color(255, 255, 255, 170));
        l.setBorder(new EmptyBorder(8, 4, 0, 0));
        menu.add(l);
    }

    private void anadir(String nombre, JPanel panel) {
        centro.add(panel, nombre);
        panel.setName(nombre);
        JButton b = new JButton(nombre);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.addActionListener(e -> {
            mostrar(nombre);
            if (panel instanceof Recargable r) r.recargar();   // datos frescos al entrar
        });
        menu.add(b);
    }

    private void mostrar(String nombre) {
        cartas.show(centro, nombre);
    }
}
