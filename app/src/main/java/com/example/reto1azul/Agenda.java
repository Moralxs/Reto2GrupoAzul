package com.example.reto1azul;


import android.os.Bundle;
import android.content.Intent;
import android.provider.CalendarContract;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;


import android.content.Intent;
import android.widget.Button;


import androidx.appcompat.app.AppCompatActivity;


import java.util.Calendar;


public class CalendarActivity extends AppCompatActivity {


    EditText txtTitulo, txtLugar;
    Button btnAnadirEvento, btnAbrirCalendario;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_calendar);


        txtTitulo = findViewById(R.id.txtTitulo);
        txtLugar = findViewById(R.id.txtLugar);


        btnAnadirEvento =
                findViewById(R.id.btnAnadirEvento);


        btnAbrirCalendario =
                findViewById(R.id.btnAbrirCalendario);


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


            Intent intent = new Intent(
                    Intent.ACTION_VIEW,
                    CalendarContract.CONTENT_URI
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
        Button btnAgenda = findViewById(R.id.btnAgenda);


        btnAgenda.setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    CalendarActivity.class
            );


            startActivity(intent);
        });
    }
}


