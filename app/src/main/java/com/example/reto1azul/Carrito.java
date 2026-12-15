package com.example.reto1azul;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Pedido que se está preparando. Guarda los datos de todas las pantallas
 * (Pedidos -> Catálogo -> Resumen) hasta que se confirma o se cancela.
 * Es estático: no se pierde al cambiar de pantalla ni al girar el móvil.
 */
final class Carrito {

    /** Una línea del pedido: un artículo y su cantidad. Precios en céntimos. */
    static final class Linea {
        final long productoId;
        final String codigo, nombre, imagen;
        final long precio;
        final int stock;
        int cantidad;

        Linea(long productoId, String codigo, String nombre, String imagen, long precio, int stock) {
            this.productoId = productoId;
            this.codigo = codigo;
            this.nombre = nombre;
            this.imagen = imagen;
            this.precio = precio;
            this.stock = stock;
        }

        long subtotal() {
            return precio * cantidad;
        }
    }

    // Cabecera del pedido
    private static long partnerId;
    private static String partner;
    private static String fecha;
    // Líneas en el orden en que se añadieron
    private static final ArrayList<Linea> lineas = new ArrayList<>();

    private Carrito() {
    }

    /** Empieza un pedido nuevo para un partner (o cambia el partner del pedido en curso). */
    static void empezar(long id, String nombre, String hoy) {
        partnerId = id;
        partner = nombre;
        if (fecha == null) fecha = hoy;
    }

    static boolean activo() {
        return partner != null;
    }

    static long partnerId() {
        return partnerId;
    }

    static String partner() {
        return partner;
    }

    static String fecha() {
        return fecha;
    }

    static List<Linea> lineas() {
        return Collections.unmodifiableList(lineas);
    }

    /**
     * Suma una unidad del artículo. Si ya estaba en el pedido no se repite la línea.
     * Devuelve false si no queda stock para añadir otra unidad.
     */
    static boolean anadir(long productoId, String codigo, String nombre, String imagen, long precio, int stock) {
        for (Linea l : lineas) {
            if (l.productoId == productoId) return cambiarCantidad(l, l.cantidad + 1);
        }
        if (stock < 1) return false;
        Linea nueva = new Linea(productoId, codigo, nombre, imagen, precio, stock);
        nueva.cantidad = 1;
        lineas.add(nueva);
        return true;
    }

    /** Cambia la cantidad de una línea (entre 1 y el stock disponible). */
    static boolean cambiarCantidad(Linea linea, int cantidad) {
        if (cantidad < 1 || cantidad > linea.stock) return false;
        linea.cantidad = cantidad;
        return true;
    }

    static void quitar(Linea linea) {
        lineas.remove(linea);
    }

    /** Número total de unidades (lo que se muestra en "Cesta (n)"). */
    static int unidades() {
        int n = 0;
        for (Linea l : lineas) n += l.cantidad;
        return n;
    }

    static long total() {
        long total = 0;
        for (Linea l : lineas) total += l.subtotal();
        return total;
    }

    /** Se llama al confirmar, al cancelar y al cerrar sesión. */
    static void vaciar() {
        partnerId = 0;
        partner = null;
        fecha = null;
        lineas.clear();
    }
}
