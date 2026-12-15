package com.example.reto1azul;

import org.json.JSONException;
import org.json.JSONObject;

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

    /** Datos del pedido como JSON (se usa en el registro de cambios). */
    public JSONObject toJson() {
        JSONObject objeto = new JSONObject();
        try {
            objeto.put("numero", numero);
            objeto.put("nombre", nombre);
            objeto.put("descripcion", descripcion);
            objeto.put("fecha", fecha);
            objeto.put("partner", partner);
            objeto.put("total", total);
        } catch (JSONException e) {
            // put solo falla con claves nulas o números no válidos, que aquí no hay.
        }
        return objeto;
    }
}
