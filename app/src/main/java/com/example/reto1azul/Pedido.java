package com.example.reto1azul;

import java.util.List;

/** Modelo de datos: pedido confirmado con su cabecera y sus líneas. */
public class Pedido {
    // final impide modificar los datos una vez confirmado el pedido.
    public final int numero;
    public final String fecha, partner, comercial;
    public final List<LineaPedido> lineas;

    public Pedido(int numero, String fecha, String partner, String comercial,
                  List<LineaPedido> lineas) {
        this.numero = numero;
        this.fecha = fecha;
        this.partner = partner;
        this.comercial = comercial;
        this.lineas = lineas;
    }

    public double total() {
        double total = 0;
        for (LineaPedido l : lineas) total += l.subtotal();
        return total;
    }
}
