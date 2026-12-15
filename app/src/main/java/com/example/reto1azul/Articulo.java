package com.example.reto1azul;

/** Modelo de datos: artículo del catálogo que se puede añadir a un pedido. */
public class Articulo {
    public final String codigo, nombre, tipo;
    public final double precio;
    public final int existencias;
    public final int imagen; // recurso drawable

    public Articulo(String codigo, String nombre, String tipo, double precio,
                    int existencias, int imagen) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.tipo = tipo;
        this.precio = precio;
        this.existencias = existencias;
        this.imagen = imagen;
    }
}
