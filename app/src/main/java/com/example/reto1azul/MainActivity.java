package com.example.reto1azul;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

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

    // Datos de contacto de la delegación (se muestran en main.xml).
    private static final String TELEFONO = "943000000";
    private static final String EMAIL = "gipuzkoa@decasport.example";
    // Berio Pasealekua, 50, 20018 Donostia (coordenadas de OpenStreetMap).
    private static final String DIRECCION = "Berio Pasealekua 50, 20018 Donostia";
    private static final LatLng UBICACION = new LatLng(43.3045, -2.0166);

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

        // Teléfono: abre el marcador con el número ya escrito (ACTION_DIAL no necesita permisos).
        TextView txtTelefono = findViewById(R.id.txtTelefono);
        txtTelefono.setOnClickListener(v ->
                abrir(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + TELEFONO)),
                        "No hay una aplicación de teléfono disponible"));

        // Email: abre la app de correo con el destinatario ya puesto.
        TextView txtEmail = findViewById(R.id.txtEmail);
        txtEmail.setOnClickListener(v -> {
            Intent correo = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + EMAIL));
            correo.putExtra(Intent.EXTRA_SUBJECT, "Contacto DecaSport");
            abrir(correo, "No hay una aplicación de correo disponible");
        });

        // Abre la dirección en la app de Google Maps (o en el navegador si no está instalada).
        // No depende de la API key, así que funciona aunque el mapa incrustado no cargue.
        Button btnMapa = findViewById(R.id.btnMapa);
        if (btnMapa != null) {
            btnMapa.setOnClickListener(v -> {
                Uri direccion = Uri.parse("https://www.google.com/maps/search/?api=1&query="
                        + Uri.encode(DIRECCION));
                abrir(new Intent(Intent.ACTION_VIEW, direccion),
                        "No hay una aplicación de mapas ni navegador disponible");
            });
        }
    }

    // Lanza otra app (teléfono, correo...). Si no hay ninguna instalada, avisa en vez de cerrarse.
    private void abrir(Intent intent, String mensajeSiNoHay) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, mensajeSiNoHay, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;

        // Añadir marcador
        mMap.addMarker(
                new MarkerOptions()
                        .position(UBICACION)
                        .title("DecaSport")
                        .snippet("Berio Pasealekua, 50")
        );

        // Centrar el mapa
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(UBICACION, 16));
    }
}