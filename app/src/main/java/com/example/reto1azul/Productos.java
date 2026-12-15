package com.example.reto1azul;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class Productos extends AppCompatActivity {

    private int contadorCesta = 0;
    private TextView txtCesta;
    private LinearLayout listaProductos;
    private MenuLateral menu;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.productos);

        menu = new MenuLateral(this);
        if (isFinishing()) return;

        txtCesta = findViewById(R.id.txtCesta);
        listaProductos = findViewById(R.id.listaProductos);

        Datos datos = new Datos(this);
        try (android.database.Cursor c = datos.consultar(
                "SELECT nombre,precio_venta,descripcion,imagen FROM productos ORDER BY id")) {
            while (c.moveToNext()) {
                int imagen = R.drawable.decasport;
                if ("bici".equals(c.getString(3))) imagen = R.drawable.bici;
                if ("images__1_".equals(c.getString(3))) imagen = R.drawable.images__1_;
                String precio = String.format(java.util.Locale.FRANCE, "%.2f €", c.getLong(1) / 100.0);
                cargarProducto(c.getString(0), precio, c.getString(2), imagen);
            }
        }
    }

    private void cargarProducto(
            String nombre,
            String precio,
            String descripcion,
            int imagen
    ) {
        View vista = LayoutInflater.from(this)
                .inflate(R.layout.item_producto,
                        listaProductos, false);

        TextView txtNombre = vista.findViewById(R.id.txtNombre);
        TextView txtPrecio = vista.findViewById(R.id.txtPrecio);
        TextView txtDescripcion =
                vista.findViewById(R.id.txtDescripcion);

        ImageView imgProducto =
                vista.findViewById(R.id.imgProducto);

        Button btnAnadir =
                vista.findViewById(R.id.btnAnadir);

        LinearLayout colores =
                vista.findViewById(R.id.colores);

        txtNombre.setText(nombre);
        txtPrecio.setText(precio);
        txtDescripcion.setText(descripcion);
        imgProducto.setImageResource(imagen);

        // Colores disponibles
        int[] coloresDisponibles = {
                0xFF1768C5,
                0xFF000000,
                0xFFE53935,
                0xFFBDBDBD
        };

        for (int color : coloresDisponibles) {
            View circulo = new View(this);

            LinearLayout.LayoutParams parametros =
                    new LinearLayout.LayoutParams(30, 30);

            parametros.setMargins(5, 5, 10, 5);

            circulo.setLayoutParams(parametros);
            circulo.setBackground(
                    getDrawable(R.drawable.fondo_color)
            );
            circulo.setBackgroundTintList(
                    ColorStateList.valueOf(color)
            );

            circulo.setOnClickListener(v -> Toast.makeText(
                    this,
                    "Color seleccionado",
                    Toast.LENGTH_SHORT
            ).show());

            colores.addView(circulo);
        }

        // Añadir producto a la cesta
        btnAnadir.setOnClickListener(v -> {
            contadorCesta++;

            txtCesta.setText(
                    "🛒 Cesta (" + contadorCesta + ")"
            );

            Toast.makeText(
                    this,
                    "Producto añadido a la cesta",
                    Toast.LENGTH_SHORT
            ).show();
        });

        listaProductos.addView(vista);
    }
}
