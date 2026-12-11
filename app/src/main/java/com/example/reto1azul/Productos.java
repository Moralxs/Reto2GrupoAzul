package com.example.reto1azul;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MotionEvent;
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

        txtCesta = findViewById(R.id.txtCesta);
        listaProductos = findViewById(R.id.listaProductos);

        // Cargar productos
        cargarProducto(
                "Bicicleta de Montaña DecaSport Pro",
                "599,99 €",
                "Bicicleta de montaña de alto rendimiento, ideal para todo tipo de terrenos. Ligera, resistente y con un diseño moderno.",
                R.drawable.bici
        );

        cargarProducto(
                "Zapatillas Deportivas DecaSport",
                "79,99 €",
                "Zapatillas deportivas cómodas y ligeras, perfectas para entrenamientos y actividades al aire libre.",
                R.drawable.images__1_
        );
    }

    private void cargarProducto(
            String nombre,
            String precio,
            String descripcion,
            int imagen
    ) {
        if (listaProductos == null) return;

        View vista = LayoutInflater.from(this)
                .inflate(R.layout.item_producto,
                        listaProductos, false);

        TextView txtNombre = vista.findViewById(R.id.txtNombre);
        TextView txtPrecio = vista.findViewById(R.id.txtPrecio);
        TextView txtDescripcion = vista.findViewById(R.id.txtDescripcion);
        ImageView imgProducto = vista.findViewById(R.id.imgProducto);
        Button btnAnadir = vista.findViewById(R.id.btnAnadir);
        LinearLayout colores = vista.findViewById(R.id.colores);

        if (txtNombre != null) txtNombre.setText(nombre);
        if (txtPrecio != null) txtPrecio.setText(precio);
        if (txtDescripcion != null) txtDescripcion.setText(descripcion);
        if (imgProducto != null) imgProducto.setImageResource(imagen);

        // Colores disponibles
        int[] coloresDisponibles = {
                0xFF1768C5,
                0xFF000000,
                0xFFE53935,
                0xFFBDBDBD
        };

        if (colores != null) {
            for (int color : coloresDisponibles) {
                View circulo = new View(this);
                LinearLayout.LayoutParams parametros =
                        new LinearLayout.LayoutParams(40, 40);
                parametros.setMargins(5, 5, 10, 5);
                circulo.setLayoutParams(parametros);

                circulo.setBackground(
                        androidx.appcompat.content.res.AppCompatResources.getDrawable(this, R.drawable.fondo_color)
                );
                circulo.setBackgroundTintList(
                        android.content.res.ColorStateList.valueOf(color)
                );

                circulo.setOnClickListener(v -> Toast.makeText(
                        Productos.this,
                        "Color seleccionado",
                        Toast.LENGTH_SHORT
                ).show());

                colores.addView(circulo);
            }
        }

        // Añadir producto a la cesta
        if (btnAnadir != null) {
            btnAnadir.setOnClickListener(v -> {
                contadorCesta++;
                if (txtCesta != null) {
                    txtCesta.setText("🛒 Cesta (" + contadorCesta + ")");
                }
                Toast.makeText(
                        Productos.this,
                        "Producto añadido a la cesta",
                        Toast.LENGTH_SHORT
                ).show();
            });
        }

        listaProductos.addView(vista);
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent event) {
        if (menu != null) {
            menu.procesarRaton(event);
        }
        return super.dispatchGenericMotionEvent(event);
    }
}
