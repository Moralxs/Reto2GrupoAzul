package com.example.reto1azul;

/** Modelo de datos: representa un pedido registrado. */
public class Pedido {
    // final impide modificar los datos una vez creado el pedido.
    public final int numero;
    public final String nombre, descripcion, fecha, partner;
    public final double total;

    public Pedido(int numero, String nombre, String descripcion, String fecha,
                  String partner, double total) {
        this.numero = numero;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.fecha = fecha;
        this.partner = partner;
        this.total = total;
    }
}
