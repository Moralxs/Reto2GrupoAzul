package com.example.reto1azul;

import android.database.Cursor;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

/** Catálogo de la delegación: lee los artículos de SQLite y los agrupa por tipo. */
public class Productos extends AppCompatActivity {

    private static final Locale ES = Locale.forLanguageTag("es-ES");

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

        cargarCatalogo(new Datos(this));
    }

    // Se ordena por tipo: cada vez que cambia el tipo se añade un título de grupo.
    private void cargarCatalogo(Datos datos) {
        String sql = "SELECT sku, nombre, precio_venta, stock_actual, coalesce(descripcion,''), " +
                "coalesce(imagen,''), coalesce(tipo,'Otros') FROM productos ORDER BY tipo, nombre";
        String tipoAnterior = null;
        try (Cursor c = datos.consultar(sql)) {
            while (c.moveToNext()) {
                String tipo = c.getString(6);
                if (!tipo.equals(tipoAnterior)) {
                    anadirTitulo(tipo);
                    tipoAnterior = tipo;
                }
                anadirProducto(c.getString(0), c.getString(1), c.getLong(2),
                        c.getInt(3), c.getString(4), c.getString(5));
            }
        }
    }

    private void anadirTitulo(String tipo) {
        TextView titulo = (TextView) LayoutInflater.from(this)
                .inflate(R.layout.titulo_tipo, listaProductos, false);
        titulo.setText(tipo);
        listaProductos.addView(titulo);
    }

    private void anadirProducto(String codigo, String nombre, long precioCentimos,
                                int existencias, String descripcion, String imagen) {
        View vista = LayoutInflater.from(this)
                .inflate(R.layout.item_producto, listaProductos, false);

        ImageView imgProducto = vista.findViewById(R.id.imgProducto);
        TextView txtCodigo = vista.findViewById(R.id.txtCodigo);
        TextView txtNombre = vista.findViewById(R.id.txtNombre);
        TextView txtPrecio = vista.findViewById(R.id.txtPrecio);
        TextView txtStock = vista.findViewById(R.id.txtStock);
        TextView txtDescripcion = vista.findViewById(R.id.txtDescripcion);
        Button btnAnadir = vista.findViewById(R.id.btnAnadir);

        imgProducto.setImageResource(imagenDe(imagen));
        txtCodigo.setText(getString(R.string.producto_codigo, codigo));
        txtNombre.setText(nombre);
        // Los precios se guardan en céntimos para no perder decimales.
        txtPrecio.setText(String.format(ES, getString(R.string.producto_precio), precioCentimos / 100.0));
        txtStock.setText(getString(R.string.producto_existencias, existencias));
        txtDescripcion.setText(descripcion);

        btnAnadir.setOnClickListener(v -> {
            contadorCesta++;
            txtCesta.setText(getString(R.string.cesta_contador, contadorCesta));
            Toast.makeText(this, R.string.producto_anadido, Toast.LENGTH_SHORT).show();
        });

        listaProductos.addView(vista);
    }

    // La columna imagen guarda el nombre del fichero de res/drawable.
    // Si todavía no existe esa imagen se muestra el logo de DecaSport.
    private int imagenDe(String nombre) {
        int id = nombre.isEmpty() ? 0 : getResources().getIdentifier(nombre, "drawable", getPackageName());
        return id != 0 ? id : R.drawable.decasport;
    }
}
