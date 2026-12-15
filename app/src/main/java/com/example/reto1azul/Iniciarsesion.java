package com.example.reto1azul;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class Iniciarsesion extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.iniciar_sesion);

        EditText etEmail = findViewById(R.id.edit_text);
        EditText etPass = findViewById(R.id.edit_text2);
        Button btnEntrar = findViewById(R.id.button7);

        btnEntrar.setOnClickListener(v -> {
            String email = etEmail.getText().toString().trim();
            String pass = etPass.getText().toString();

            if (email.isEmpty() || pass.isEmpty()) {
                Toast.makeText(Iniciarsesion.this, "Rellena email y contraseña", Toast.LENGTH_SHORT).show();
                return;
            }

            // Nombre = parte del email antes de la @
            String nombre = email.contains("@") ? email.substring(0, email.indexOf("@")) : email;

            // Se guarda para que el menú muestre "Hola, nombre" en todas las pantallas.
            getSharedPreferences(MenuLateral.PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putString(MenuLateral.CLAVE_NOMBRE, nombre)
                    .apply();

            startActivity(new Intent(Iniciarsesion.this, MainActivity.class));
            finish(); // evita volver al login con el botón atrás
        });
    }
}