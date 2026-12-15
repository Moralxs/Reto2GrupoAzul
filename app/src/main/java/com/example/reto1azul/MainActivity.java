package com.example.reto1azul;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;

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

    private GoogleMap mMap;
    private MenuLateral menu;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.main);

        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        // Menú flotante (incluye el saludo y "Cerrar sesión"). Debe ir después de setContentView.
        menu = new MenuLateral(this);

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
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(donostia, 15));
    }
}