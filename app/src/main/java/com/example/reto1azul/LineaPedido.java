package com.example.reto1azul;

/** Una línea de pedido: artículo, cantidad y precio unitario en el momento del pedido. */
public class LineaPedido {
    public final String codigo, nombre;
    public final double precio;
    public int cantidad;

    public LineaPedido(String codigo, String nombre, double precio, int cantidad) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.precio = precio;
        this.cantidad = cantidad;
    }

    public double subtotal() {
        return precio * cantidad;
    }
}
