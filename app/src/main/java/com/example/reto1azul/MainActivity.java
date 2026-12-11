package com.example.reto1azul;

import android.content.Intent;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;

public class MainActivity extends AppCompatActivity implements OnMapReadyCallback {

    private TextView tvSaludo;
    private GoogleMap mMap;
    private MenuLateral menu;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        menu = new MenuLateral(this);

        tvSaludo = findViewById(R.id.tvSaludo);

        // Si venimos del login, mostramos el saludo
        mostrarSaludo(getIntent().getStringExtra("nombre_usuario"));

        // Botón "Inicia sesión" -> abre el login
        Button btnLogin = findViewById(R.id.button4);
        if (btnLogin != null) {
            btnLogin.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, Iniciarsesion.class)));
        }

        // Botón "Cerrar sesión" -> quita el saludo
        Button btnLogout = findViewById(R.id.button5);
        if (btnLogout != null) {
            btnLogout.setOnClickListener(v -> {
                getIntent().removeExtra("nombre_usuario");
                mostrarSaludo(null);
            });
        }

        // Inicializar fragmento de mapa
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        Button btnMapa = findViewById(R.id.btnMapa);
        if (btnMapa != null) {
            btnMapa.setOnClickListener(v -> {
                if (mMap != null) {
                    LatLng donostia = new LatLng(43.3183, -1.9812);
                    mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(donostia, 15));
                }
            });
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;

        // Ubicación de referencia: centro de Donostia
        LatLng donostia = new LatLng(43.3183, -1.9812);

        // Añadir marcador
        mMap.addMarker(
                new MarkerOptions()
                        .position(donostia)
                        .title("DecaSport")
                        .snippet("Equipamiento deportivo")
        );

        // Centrar el mapa
        mMap.moveCamera(
                CameraUpdateFactory.newLatLngZoom(
                        donostia, 15
                )
        );
    }

    // Se llama cuando volvemos a Home desde el login (por CLEAR_TOP)
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        mostrarSaludo(intent.getStringExtra("nombre_usuario"));
    }

    private void mostrarSaludo(String nombre) {
        if (tvSaludo != null) {
            if (nombre != null && !nombre.isEmpty()) {
                tvSaludo.setText("Hola, " + nombre);
                tvSaludo.setVisibility(View.VISIBLE);
            } else {
                tvSaludo.setVisibility(View.GONE);
            }
        }
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent event) {
        if (menu != null) {
            menu.procesarRaton(event);
        }
        return super.dispatchGenericMotionEvent(event);
    }
}
