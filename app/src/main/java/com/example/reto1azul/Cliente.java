package com.example.reto1azul;

import org.json.JSONException;
import org.json.JSONObject;

/** Modelo de datos: representa un cliente y sus cinco datos personales. */
public class Cliente {
    // final impide modificar el identificador una vez creado el cliente.
    public final int id;
    public final String nombre, direccion, telefono, email, nom_empresa;

    public Cliente(int id, String nombre, String direccion, String telefono,
                   String email, String nom_empresa) {
        this.id = id;
        this.nombre = nombre;
        this.direccion = direccion;
        this.telefono = telefono;
        this.email = email;
        this.nom_empresa = nom_empresa;
    }

    /** Datos del cliente como JSON (se usa en el registro de cambios). */
    public JSONObject toJson() {
        JSONObject objeto = new JSONObject();
        try {
            objeto.put("id", id);
            objeto.put("nombre", nombre);
            objeto.put("direccion", direccion);
            objeto.put("telefono", telefono);
            objeto.put("email", email);
            objeto.put("nom_empresa", nom_empresa);
        } catch (JSONException e) {
            // put solo falla con claves nulas, que aquí no hay.
        }
        return objeto;
    }
}
