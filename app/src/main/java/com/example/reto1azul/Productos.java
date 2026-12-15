package com.example.reto1azul;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

/**
 * Catálogo de la delegación: lee los artículos de SQLite y los agrupa por tipo.
 * Si hay un pedido empezado, "Añadir a la cesta" mete el artículo en el Carrito
 * y "Cesta (n)" lleva al resumen del pedido.
 */
public class Productos extends AppCompatActivity {

    private static final Locale ES = Locale.forLanguageTag("es-ES");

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
        txtCesta.setOnClickListener(v -> abrirResumen());

        cargarCatalogo(new Datos(this));
    }

    // Al volver del resumen las cantidades pueden haber cambiado.
    @Override
    protected void onResume() {
        super.onResume();
        if (txtCesta != null) txtCesta.setText(getString(R.string.cesta_contador, Carrito.unidades()));
    }

    private void abrirResumen() {
        if (Carrito.activo()) startActivity(new Intent(this, ResumenPedido.class));
        else sinPedido();
    }

    // Sin pedido empezado no hay partner: se ofrece ir a Pedidos para empezarlo.
    private void sinPedido() {
        new AlertDialog.Builder(this).setMessage(R.string.sin_pedido_en_curso)
                .setNegativeButton(R.string.btn_cancelar, null)
                .setPositiveButton(R.string.btn_ir_pedidos, (d, w) -> {
                    Intent intent = new Intent(this, Pedidos.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    startActivity(intent);
                }).show();
    }

    // Se ordena por tipo: cada vez que cambia el tipo se añade un título de grupo.
    private void cargarCatalogo(Datos datos) {
        String sql = "SELECT id, sku, nombre, precio_venta, stock_actual, coalesce(descripcion,''), " +
                "coalesce(imagen,''), coalesce(tipo,'Otros') FROM productos ORDER BY tipo, nombre";
        String tipoAnterior = null;
        try (Cursor c = datos.consultar(sql)) {
            while (c.moveToNext()) {
                String tipo = c.getString(7);
                if (!tipo.equals(tipoAnterior)) {
                    anadirTitulo(tipo);
                    tipoAnterior = tipo;
                }
                anadirProducto(c.getLong(0), c.getString(1), c.getString(2), c.getLong(3),
                        c.getInt(4), c.getString(5), c.getString(6));
            }
        }
    }

    private void anadirTitulo(String tipo) {
        TextView titulo = (TextView) LayoutInflater.from(this)
                .inflate(R.layout.titulo_tipo, listaProductos, false);
        titulo.setText(tipo);
        listaProductos.addView(titulo);
    }

    private void anadirProducto(long id, String codigo, String nombre, long precioCentimos,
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
            if (!Carrito.activo()) {
                sinPedido();
                return;
            }
            // Si ya está en el pedido se suma una unidad; nunca más que las existencias.
            if (Carrito.anadir(id, codigo, nombre, imagen, precioCentimos, existencias)) {
                txtCesta.setText(getString(R.string.cesta_contador, Carrito.unidades()));
                Toast.makeText(this, R.string.producto_anadido, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, R.string.sin_stock, Toast.LENGTH_SHORT).show();
            }
        });

        listaProductos.addView(vista);
    }

    // La columna imagen guarda el nombre del fichero de res/drawable.
    // Si todavía no existe esa imagen se muestra el logo de DecaSport.
    private int imagenDe(String nombre) {
        return imagenDe(this, nombre);
    }

    static int imagenDe(android.content.Context context, String nombre) {
        int id = nombre.isEmpty() ? 0 : context.getResources().getIdentifier(nombre, "drawable", context.getPackageName());
        return id != 0 ? id : R.drawable.decasport;
    }
}
