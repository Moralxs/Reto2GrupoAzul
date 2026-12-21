package interfaz;

import erp.Usuarios.Permiso;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import util.Sesion;

/**
 * Ventana principal: menú lateral por secciones (como las apps de Odoo) y una pantalla en el centro.
 * Cada usuario solo ve las opciones que permite su rol. Ctrl+1..9 salta entre las primeras pantallas.
 */
class MainFrame extends JFrame {
    private final CardLayout cartas = new CardLayout();
    private final JPanel centro = new JPanel(cartas);
    private final JPanel menu = new JPanel(new GridLayout(0, 1, 0, 4));
    private final List<JButton> botones = new ArrayList<>();
    private JButton activo;

    MainFrame() {
        super("Decasport ERP - " + Sesion.usuario());
        if (!Sesion.activa()) throw new IllegalStateException("No se puede abrir sin iniciar sesión.");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        ImageIcon icono = UI.logo(64);
        if (icono != null) setIconImage(icono.getImage());

        menu.setBackground(UI.PRINCIPAL);
        menu.setBorder(new EmptyBorder(12, 8, 12, 8));

        boolean crm = Sesion.puede(Permiso.CRM);
        OportunidadesPanel oportunidades = crm ? new OportunidadesPanel() : null;
        PresupuestosPanel presupuestos = crm ? new PresupuestosPanel() : null;
        SeguimientoPanel seguimiento = crm ? new SeguimientoPanel() : null;
        PedidosPanel pedidos = new PedidosPanel();

        if (crm) {
            // Saltos entre pantallas del ciclo comercial
            oportunidades.alPresupuestar = o -> { mostrar("Presupuestos"); presupuestos.nuevoDesde(o); };
            oportunidades.alVerSeguimiento = o -> { mostrar("Seguimiento"); seguimiento.filtrar(o.id()); };
            presupuestos.alVerSeguimiento = id -> { mostrar("Seguimiento"); seguimiento.filtrar(id); };
            presupuestos.alCrearPedido = pedidos::recargar;
        }

        seccion("Ventas");
        anadir("Inicio", new InicioPanel());
        if (crm) {
            anadir("Oportunidades", oportunidades);
            anadir("Presupuestos", presupuestos);
            anadir("Seguimiento", seguimiento);
        }
        anadir("Pedidos", pedidos);
        if (crm) anadir("Agenda", new AgendaPanel());
        seccion("Datos maestros");
        if (Sesion.puede(Permiso.DATOS_MAESTROS)) {
            anadir("Clientes", Modulos.clientes());
            anadir("Partners", Modulos.partners());
        }
        anadir("Productos", new ProductosPanel());
        anadir("Inventario", new InventarioPanel());
        if (Sesion.puede(Permiso.INFORMES) || Sesion.puede(Permiso.ACTIVIDAD) || Sesion.puede(Permiso.CONFIGURACION))
            seccion("Sistema");
        if (Sesion.puede(Permiso.INFORMES)) anadir("Informes", new InformesPanel());
        if (Sesion.puede(Permiso.ACTIVIDAD)) anadir("Actividad", Paginas.actividad());
        if (Sesion.puede(Permiso.CONFIGURACION)) anadir("Configuración", new ConfiguracionPanel());

        JPanel lateral = new JPanel(new BorderLayout());
        lateral.setBackground(UI.PRINCIPAL);
        lateral.add(menu, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(lateral, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.setPreferredSize(new Dimension(190, 0));
        add(cabecera(), BorderLayout.NORTH);
        add(scroll, BorderLayout.WEST);
        add(centro);
        setSize(1280, 800);
        setMinimumSize(new Dimension(960, 620));
        setLocationRelativeTo(null);
        marcar(botones.get(0));
    }

    /** Barra superior: logo, empresa y usuario con su rol, y cerrar sesión. */
    private JPanel cabecera() {
        JPanel c = new JPanel(new BorderLayout());
        c.setBackground(Color.WHITE);
        c.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xDDDDDD)),
                new EmptyBorder(4, 12, 4, 12)));
        ImageIcon logo = UI.logo(110);
        JLabel marca = new JLabel(logo);
        marca.setText(util.Empresa.nombre() + " · " + util.Empresa.delegacion());
        marca.setForeground(UI.GRIS);
        marca.getAccessibleContext().setAccessibleName("Decasport");
        c.add(marca, BorderLayout.WEST);
        JLabel quien = new JLabel(Sesion.usuario() + " (" + Sesion.cuenta().rol() + ")");
        JButton salir = UI.boton("Cerrar sesión", false);
        UI.ayuda(salir, "Cerrar sesión y volver al acceso", 'Q');
        salir.addActionListener(e -> {
            if (!UI.confirmar(this, "¿Cerrar la sesión?")) return;
            Sesion.cerrar();
            dispose();
            new LoginFrame().setVisible(true);
        });
        c.add(UI.fila(FlowLayout.RIGHT, quien, salir), BorderLayout.EAST);
        return c;
    }

    private void seccion(String texto) {
        JLabel l = new JLabel(texto.toUpperCase());
        l.setForeground(new Color(255, 255, 255, 190));
        l.setBorder(new EmptyBorder(8, 4, 0, 0));
        menu.add(l);
    }

    private void anadir(String nombre, JPanel panel) {
        centro.add(panel, nombre);
        panel.setName(nombre);
        JButton b = new JButton(nombre);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setName(nombre);
        int n = botones.size() + 1;
        b.getAccessibleContext().setAccessibleDescription("Abrir " + nombre);
        if (n <= 9) {
            b.setToolTipText(nombre + " (Ctrl+" + n + ")");
            UI.atajo((JComponent) getContentPane(), "ctrl " + n, b::doClick);
        }
        b.addActionListener(e -> {
            mostrar(nombre);
            if (panel instanceof Recargable r) r.recargar();   // datos frescos al entrar
        });
        botones.add(b);
        menu.add(b);
    }

    private void mostrar(String nombre) {
        cartas.show(centro, nombre);
        botones.stream().filter(b -> b.getName().equals(nombre)).findFirst().ifPresent(this::marcar);
    }

    /** Resalta en el menú la pantalla abierta. */
    private void marcar(JButton b) {
        if (activo != null) activo.setFont(activo.getFont().deriveFont(Font.PLAIN));
        activo = b;
        b.setFont(b.getFont().deriveFont(Font.BOLD));
    }
}
