package interfaz;

import java.awt.*;
import javax.swing.*;

class PedidosPanel extends JPanel {
    private final CardLayout cartas = new CardLayout();

    PedidosPanel() {
        setLayout(cartas);
        JTable lista = UI.tabla(UI.modelo(
                new String[]{"Nº", "Fecha", "Partner", "Comercial", "Total", "Estado"},
                new Object[][]{{"P001", "17/12/2026", "Deportes Ane", "Iker", "59,70", "Borrador"}}));
        JButton nuevo = UI.boton("Nuevo pedido", true);
        JButton abrir = UI.boton("Abrir", false);
        nuevo.addActionListener(e -> cartas.show(this, "ficha"));
        abrir.addActionListener(e -> cartas.show(this, "ficha"));
        add(UI.pagina("Pedidos", new JScrollPane(lista), nuevo, abrir), "lista");
        add(ficha(), "ficha");
    }

    private JPanel ficha() {
        JPanel cabecera = UI.formulario(
                new String[]{"Partner", "Comercial", "Delegación", "Fecha pedido", "Fecha envío", "Fecha pago"},
                new JComponent[]{new JComboBox<>(new String[]{"Deportes Ane", "Mendi Sport"}),
                        new JComboBox<>(new String[]{"Iker", "Leire"}), new JTextField("Gipuzkoa"),
                        new JTextField(java.time.LocalDate.now().toString()), new JTextField(), new JTextField()});
        JTable lineas = UI.tabla(UI.modelo(
                new String[]{"Código", "Producto", "Cantidad", "Precio", "Subtotal"},
                new Object[][]{{"BAL01", "Balón de fútbol", 3, "19,90", "59,70"}}));

        JButton volver = UI.boton("Volver", false);
        JButton anadir = UI.boton("Añadir producto", false);
        JButton quitar = UI.boton("Quitar línea", false);
        JButton confirmar = UI.boton("Confirmar pedido", true);
        volver.addActionListener(e -> cartas.show(this, "lista"));
        for (JButton b : new JButton[]{anadir, quitar, confirmar}) b.addActionListener(e -> UI.pendiente(this));

        JLabel total = new JLabel("Total: 59,70 €", SwingConstants.RIGHT);
        total.setFont(total.getFont().deriveFont(Font.BOLD, 18f));
        JPanel abajo = new JPanel(new BorderLayout(0, 8));
        abajo.add(UI.fila(FlowLayout.LEFT, anadir, quitar), BorderLayout.NORTH);
        abajo.add(new JScrollPane(lineas));
        abajo.add(total, BorderLayout.SOUTH);

        JPanel cuerpo = new JPanel(new BorderLayout(0, 8));
        cuerpo.add(cabecera, BorderLayout.NORTH);
        cuerpo.add(abajo);
        return UI.pagina("Pedido", cuerpo, volver, confirmar);
    }
}
