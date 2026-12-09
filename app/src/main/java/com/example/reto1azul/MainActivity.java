package com.example.reto1azul;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.MotionEvent;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MainActivity extends AppCompatActivity {

    private TextView tvSaludo;
    private MenuLateral menu;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        tvSaludo = findViewById(R.id.tvSaludo);
        // Inicializamos el menu compartido con Clientes.
        menu = new MenuLateral(this);

        // Si venimos del login, mostramos el saludo
        mostrarSaludo(getIntent().getStringExtra("nombre_usuario"));

        // Botón "Inicia sesión" -> abre el login
        Button btnLogin = findViewById(R.id.button4);
        btnLogin.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, Iniciarsesion.class));
        });

        // Botón "Cerrar sesión" -> quita el saludo
        Button btnLogout = findViewById(R.id.button5);
        btnLogout.setOnClickListener(v -> {
            getIntent().removeExtra("nombre_usuario");
            mostrarSaludo(null);
        });
    }

    // Se llama cuando volvemos a Home desde el login (por CLEAR_TOP)
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        mostrarSaludo(intent.getStringExtra("nombre_usuario"));
    }

    // El controlador abre el menu al acercar el raton al borde izquierdo.
    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent event) {
        if (menu != null) menu.procesarRaton(event);
        return super.dispatchGenericMotionEvent(event);
    }

    private void mostrarSaludo(String nombre) {
        if (nombre != null) {
            tvSaludo.setText("Hola, " + nombre);
            tvSaludo.setVisibility(View.VISIBLE);
        } else {
            tvSaludo.setVisibility(View.GONE);
        }
    }
}