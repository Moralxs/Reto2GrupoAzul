package interfaz;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

class MainFrame extends JFrame {
    private final CardLayout cartas = new CardLayout();
    private final JPanel centro = new JPanel(cartas);
    private final JPanel menu = new JPanel(new GridLayout(0, 1, 0, 4));

    MainFrame(String usuario) {
        super("Decasport ERP - " + usuario);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        menu.setBackground(UI.PRINCIPAL);
        menu.setBorder(new EmptyBorder(12, 8, 12, 8));

        anadir("Inicio", Paginas.inicio());
        anadir("Partners", Modulos.partners());
        anadir("Clientes", Modulos.clientes());
        anadir("Pedidos", new PedidosPanel());
        anadir("Productos", new ProductosPanel());
        anadir("Inventario", new InventarioPanel());
        anadir("Comerciales", new ModuloPanel("Comerciales", Comerciales.COLUMNAS, Comerciales.FILAS));
        anadir("Agenda", new AgendaPanel());
        anadir("Informes", Paginas.informes());
        anadir("Actividad", Paginas.actividad());
        anadir("Configuración", Paginas.configuracion());

        JPanel lateral = new JPanel(new BorderLayout());
        lateral.setBackground(UI.PRINCIPAL);
        lateral.add(menu, BorderLayout.NORTH);
        lateral.setPreferredSize(new Dimension(180, 0));
        add(lateral, BorderLayout.WEST);
        add(centro);
        setSize(1100, 700);
        setMinimumSize(new Dimension(850, 550));
        setLocationRelativeTo(null);
    }

    private void anadir(String nombre, JPanel panel) {
        centro.add(panel, nombre);
        JButton b = new JButton(nombre);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.addActionListener(e -> cartas.show(centro, nombre));
        menu.add(b);
    }
}
