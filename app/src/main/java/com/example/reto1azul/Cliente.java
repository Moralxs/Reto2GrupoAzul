package com.example.reto1azul;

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
}
