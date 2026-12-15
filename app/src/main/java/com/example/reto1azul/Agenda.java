package com.example.reto1azul;

import android.content.ContentUris;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.CalendarContract;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Calendar;

public class Agenda extends AppCompatActivity {

    EditText txtTitulo, txtLugar;
    Button btnAnadirEvento, btnAbrirCalendario, btnAgenda;
    private MenuLateral menu;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.agenda);

        menu = new MenuLateral(this);

        txtTitulo = findViewById(R.id.txtTitulo);
        txtLugar = findViewById(R.id.txtLugar);

        btnAnadirEvento = findViewById(R.id.btnAnadirEvento);
        btnAbrirCalendario = findViewById(R.id.btnAbrirCalendario);
        btnAgenda = findViewById(R.id.btnAgenda);

        // AÑADIR EVENTO
        btnAnadirEvento.setOnClickListener(v -> {
            String titulo = txtTitulo.getText().toString().trim();
            String lugar = txtLugar.getText().toString().trim();

            if (titulo.isEmpty()) {
                txtTitulo.setError("Introduce el título");
                return;
            }

            // Fecha: una hora después del momento actual
            Calendar inicio = Calendar.getInstance();
            inicio.add(Calendar.HOUR_OF_DAY, 1);

            Calendar fin = (Calendar) inicio.clone();
            fin.add(Calendar.HOUR_OF_DAY, 1);

            Intent intent = new Intent(
                    Intent.ACTION_INSERT,
                    CalendarContract.Events.CONTENT_URI
            );

            intent.putExtra(
                    CalendarContract.Events.TITLE,
                    titulo
            );

            intent.putExtra(
                    CalendarContract.Events.EVENT_LOCATION,
                    lugar
            );

            intent.putExtra(
                    CalendarContract.EXTRA_EVENT_BEGIN_TIME,
                    inicio.getTimeInMillis()
            );

            intent.putExtra(
                    CalendarContract.EXTRA_EVENT_END_TIME,
                    fin.getTimeInMillis()
            );

            if (intent.resolveActivity(getPackageManager()) != null) {
                // Se apunta al abrir el calendario: si el usuario cancela allí, la app no se entera.
                registrarEvento(titulo, lugar, inicio);
                startActivity(intent);
            } else {
                Toast.makeText(
                        this,
                        "No hay una aplicación de calendario disponible",
                        Toast.LENGTH_LONG
                ).show();
            }
        });

        // ABRIR CALENDARIO
        btnAbrirCalendario.setOnClickListener(v -> {
            Uri.Builder builder = CalendarContract.CONTENT_URI.buildUpon();
            builder.appendPath("time");
            ContentUris.appendId(builder, System.currentTimeMillis());

            Intent intent = new Intent(
                    Intent.ACTION_VIEW,
                    builder.build()
            );

            if (intent.resolveActivity(getPackageManager()) != null) {
                startActivity(intent);
            } else {
                Toast.makeText(
                        this,
                        "No hay una aplicación de calendario disponible",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });

        btnAgenda.setOnClickListener(v -> {
            Intent intent = new Intent(
                    Agenda.this,
                    MainActivity.class
            );
            startActivity(intent);
        });
    }

    private void registrarEvento(String titulo, String lugar, Calendar inicio) {
        JSONObject datos = new JSONObject();
        try {
            datos.put("titulo", titulo);
            datos.put("lugar", lugar);
            datos.put("inicio", new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm",
                    java.util.Locale.ROOT).format(inicio.getTime()));
        } catch (JSONException e) {
            return;
        }
        RegistroCambios.registrar(this, "agenda", RegistroCambios.ALTA, null, datos);
    }
}
