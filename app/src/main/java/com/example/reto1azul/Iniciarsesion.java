package com.example.reto1azul;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class Iniciarsesion extends AppCompatActivity {

    private static final java.util.concurrent.Executor LOGIN =
            java.util.concurrent.Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.iniciar_sesion);

        EditText etUsuario = findViewById(R.id.edit_text);
        EditText etPass = findViewById(R.id.edit_text2);
        Button btnEntrar = findViewById(R.id.button7);

        btnEntrar.setOnClickListener(v -> {
            String usuario = etUsuario.getText().toString().trim();
            String pass = etPass.getText().toString();

            if (usuario.isEmpty() || pass.isEmpty()) {
                Toast.makeText(Iniciarsesion.this, "Rellena usuario y contraseña", Toast.LENGTH_SHORT).show();
                return;
            }

            btnEntrar.setEnabled(false);
            LOGIN.execute(() -> {
                long id;
                try {
                    id = Datos.autenticar(getApplicationContext(), usuario, pass);
                } catch (RuntimeException error) {
                    android.util.Log.e("DecaSport", "Error de autenticación local", error);
                    id = -1;
                }
                final long resultado = id;
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    btnEntrar.setEnabled(true);
                    if (resultado <= 0) {
                        etPass.setText("");
                        etPass.setError(resultado == 0 ? "Usuario o contraseña incorrectos"
                                : "No se pudo consultar la base de datos");
                        etPass.requestFocus();
                        return;
                    }
                    getSharedPreferences(MenuLateral.PREFS, MODE_PRIVATE).edit()
                            .putLong(MenuLateral.CLAVE_ID, resultado)
                            .putString(MenuLateral.CLAVE_NOMBRE, usuario)
                            .apply();
                    startActivity(new Intent(this, MainActivity.class)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                    finish();
                });
            });
        });
    }
}