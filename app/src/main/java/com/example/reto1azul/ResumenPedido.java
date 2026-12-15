package com.example.reto1azul;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Última pantalla del pedido: muestra la cabecera (nº, fecha, partner, comercial),
 * las líneas con código, cantidad, precio y subtotal, y el total.
 * Se pueden cambiar cantidades o quitar artículos antes de confirmar.
 * Todo se lee del Carrito, así que al girar el móvil no se pierde nada.
 */
public class ResumenPedido extends AppCompatActivity {

    private Datos datos;
    private LinearLayout listaLineas;
    private TextView txtTotal, txtVacio;
    private MenuLateral menu;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.resumen_pedido);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.mainResumen), (v, insets) -> {
            Insets barras = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(barras.left, barras.top, barras.right, barras.bottom);
            return insets;
        });

        menu = new MenuLateral(this);
        if (isFinishing()) return;
        // Sin pedido empezado no hay nada que resumir.
        if (!Carrito.activo()) {
            finish();
            return;
        }

        datos = new Datos(this);
        listaLineas = findViewById(R.id.listaLineas);
        txtTotal = findViewById(R.id.txtTotalResumen);
        txtVacio = findViewById(R.id.txtVacioResumen);

        ((TextView) findViewById(R.id.txtNumeroResumen))
                .setText(getString(R.string.resumen_numero, datos.siguientePedido()));
        ((TextView) findViewById(R.id.txtFechaResumen))
                .setText(getString(R.string.resumen_fecha, Carrito.fecha()));
        ((TextView) findViewById(R.id.txtPartnerResumen))
                .setText(getString(R.string.resumen_partner, Carrito.partner()));
        ((TextView) findViewById(R.id.txtComercialResumen)).setText(getString(R.string.resumen_comercial,
                getString(R.string.comercial_valor, datos.comercial(), datos.usuario)));

        // Volver al catálogo: si ya estaba abierto debajo se reutiliza.
        findViewById(R.id.btnSeguirAnadiendo).setOnClickListener(v -> {
            Intent intent = new Intent(this, Productos.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });
        findViewById(R.id.btnConfirmarResumen).setOnClickListener(v -> confirmar());

        mostrarLineas();
    }

    // Se repinta toda la lista cada vez que cambia una cantidad o se quita una línea.
    private void mostrarLineas() {
        listaLineas.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);

        for (Carrito.Linea linea : Carrito.lineas()) {
            View fila = inflater.inflate(R.layout.fila_linea_pedido, listaLineas, false);
            ((ImageView) fila.findViewById(R.id.imgLinea)).setImageResource(Productos.imagenDe(this, linea.imagen));
            ((TextView) fila.findViewById(R.id.txtCodigoLinea)).setText(getString(R.string.producto_codigo, linea.codigo));
            ((TextView) fila.findViewById(R.id.txtNombreLinea)).setText(linea.nombre);
            ((TextView) fila.findViewById(R.id.txtPrecioLinea)).setText(getString(R.string.linea_precio, euros(linea.precio)));
            ((TextView) fila.findViewById(R.id.txtCantidadLinea)).setText(String.valueOf(linea.cantidad));
            ((TextView) fila.findViewById(R.id.txtSubtotalLinea)).setText(euros(linea.subtotal()));

            fila.findViewById(R.id.btnMenosLinea).setOnClickListener(v -> {
                // Con una sola unidad, "−" equivale a quitar la línea.
                if (linea.cantidad == 1) Carrito.quitar(linea);
                else Carrito.cambiarCantidad(linea, linea.cantidad - 1);
                mostrarLineas();
            });
            fila.findViewById(R.id.btnMasLinea).setOnClickListener(v -> {
                if (!Carrito.cambiarCantidad(linea, linea.cantidad + 1)) {
                    Toast.makeText(this, R.string.sin_stock, Toast.LENGTH_SHORT).show();
                }
                mostrarLineas();
            });
            fila.findViewById(R.id.btnQuitarLinea).setOnClickListener(v -> {
                Carrito.quitar(linea);
                mostrarLineas();
            });
            listaLineas.addView(fila);
        }

        txtVacio.setVisibility(Carrito.lineas().isEmpty() ? View.VISIBLE : View.GONE);
        txtTotal.setText(getString(R.string.resumen_total, euros(Carrito.total())));
    }

    private void confirmar() {
        if (Carrito.lineas().isEmpty()) {
            Toast.makeText(this, R.string.pedido_vacio, Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this).setTitle(R.string.btn_confirmar_pedido)
                .setMessage(getString(R.string.confirmar_pedido_mensaje, Carrito.partner(), euros(Carrito.total())))
                .setNegativeButton(R.string.btn_cancelar, null)
                .setPositiveButton(R.string.btn_confirmar_pedido, (d, w) -> guardar())
                .show();
    }

    // Guarda cabecera y líneas en SQLite, vacía el carrito y vuelve a la lista de pedidos.
    private void guardar() {
        long numero = datos.guardarPedido(Carrito.fecha(), Carrito.partnerId(), Carrito.partner(), Carrito.lineas());
        if (numero == 0) {
            Toast.makeText(this, R.string.pedido_no_guardado, Toast.LENGTH_LONG).show();
            return;
        }
        registrarPedido(numero);
        Carrito.vaciar();
        Toast.makeText(this, getString(R.string.pedido_registrado, numero), Toast.LENGTH_LONG).show();
        Intent intent = new Intent(this, Pedidos.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    // Apunta el pedido confirmado en el registro de cambios (pantalla Exportar).
    private void registrarPedido(long numero) {
        try {
            JSONObject pedido = new JSONObject();
            pedido.put("numero", numero);
            pedido.put("fecha", Carrito.fecha());
            pedido.put("partner", Carrito.partner());
            pedido.put("comercial", datos.comercial());
            pedido.put("total", Carrito.total() / 100.0);
            JSONArray lineas = new JSONArray();
            for (Carrito.Linea l : Carrito.lineas()) {
                JSONObject linea = new JSONObject();
                linea.put("codigo", l.codigo);
                linea.put("nombre", l.nombre);
                linea.put("cantidad", l.cantidad);
                linea.put("precio", l.precio / 100.0);
                linea.put("subtotal", l.subtotal() / 100.0);
                lineas.put(linea);
            }
            pedido.put("lineas", lineas);
            RegistroCambios.registrar(this, "pedido", RegistroCambios.ALTA, numero, pedido);
        } catch (JSONException e) {
            // El pedido ya está guardado: un fallo aquí solo deja sin apuntar el cambio.
        }
    }

    // Céntimos -> "1.234,50 €"
    private static String euros(long centimos) {
        return Pedidos.euros(centimos / 100.0);
    }
}
