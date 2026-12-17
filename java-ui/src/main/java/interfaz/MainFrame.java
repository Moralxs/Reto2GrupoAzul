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
        anadir("Partners", new ModuloPanel("Partners",
                new String[]{"Nombre", "Dirección", "Teléfono", "Email", "Comercial"},
                new Object[][]{{"Deportes Ane", "Kale Nagusia 4", "943000001", "ane@ejemplo.com", "Iker"},
                        {"Mendi Sport", "Av. Libertad 12", "943000002", "mendi@ejemplo.com", "Leire"}}));
        anadir("Pedidos", new PedidosPanel());
        anadir("Productos", new ModuloPanel("Productos",
                new String[]{"Código", "Nombre", "Categoría", "Precio", "Existencias", "Imagen"},
                new Object[][]{{"BAL01", "Balón de fútbol", "Fútbol", "19,90", 40, ""},
                        {"RAQ02", "Raqueta de pádel", "Pádel", "79,00", 12, ""}}));
        anadir("Comerciales", new ModuloPanel("Comerciales",
                new String[]{"Número", "Nombre", "Delegación", "Email"},
                new Object[][]{{"C01", "Iker", "Gipuzkoa", "iker@ejemplo.com"}}));
        anadir("Agenda", new ModuloPanel("Agenda",
                new String[]{"Fecha", "Hora", "Partner", "Comercial", "Notas"},
                new Object[][]{{"18/12/2026", "10:00", "Deportes Ane", "Iker", "Presentar catálogo"}}));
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
