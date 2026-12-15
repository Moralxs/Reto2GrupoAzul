package com.example.reto1azul;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;


import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

/**
 * Pantalla de pedidos. Arriba se empieza un pedido nuevo (partner, comercial y fecha);
 * los artículos se eligen en el catálogo y se confirma en ResumenPedido.
 * Abajo está el listado de pedidos registrados (consultar y eliminar).
 */
public class Pedidos extends AppCompatActivity {
    private static final Locale ES = Locale.forLanguageTag("es-ES");

    private final ArrayList<Pedido> pedidos = new ArrayList<>();
    private ArrayList<Datos.Opcion> partners = new ArrayList<>();
    private Datos datos;
    private LinearLayout lista;
    private Spinner spinnerPartner;
    private TextView total, numeroNuevo, articulos;
    private View btnResumen;
    private MenuLateral menu;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.pedidos);
        // Evita que el contenido quede debajo de la barra de estado o navegación.
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.mainPedidos), (v, insets) -> {
            Insets barras = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(barras.left, barras.top, barras.right, barras.bottom);
            return insets;
        });

        menu = new MenuLateral(this);
        if (isFinishing()) return;
        lista = findViewById(R.id.listaPedidos);
        total = findViewById(R.id.totalPedidos);
        numeroNuevo = findViewById(R.id.numeroNuevoPedido);
        articulos = findViewById(R.id.txtArticulosPedido);
        spinnerPartner = findViewById(R.id.spinnerPartner);
        btnResumen = findViewById(R.id.btnResumenPedido);
        datos = new Datos(this);

        // Comercial: el usuario con la sesión iniciada. Fecha: la de hoy.
        ((TextView) findViewById(R.id.txtComercialPedido))
                .setText(getString(R.string.comercial_valor, datos.comercial(), datos.usuario));
        prepararPartners();

        findViewById(R.id.btnLimpiarPedido).setOnClickListener(v -> cancelar());
        findViewById(R.id.btnConfirmarPedido).setOnClickListener(v -> elegirArticulos());
        btnResumen.setOnClickListener(v -> startActivity(new Intent(this, ResumenPedido.class)));
    }

    // Se repinta al volver del catálogo o del resumen (pueden haber cambiado el carrito o la lista).
    @Override
    protected void onResume() {
        super.onResume();
        if (datos == null) return;
        ((TextView) findViewById(R.id.txtFechaPedido))
                .setText(Carrito.activo() ? Carrito.fecha() : hoy());
        mostrarCarrito();
        datos.cargarPedidos(pedidos);
        mostrarPedidos();
    }

    static String hoy() {
        return new SimpleDateFormat("dd/MM/yyyy", ES).format(new Date());
    }

    // Desplegable de partners. Un cliente solo ve su propia empresa.
    private void prepararPartners() {
        partners = datos.partners();
        ArrayAdapter<Datos.Opcion> adaptador = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, partners);
        adaptador.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerPartner.setAdapter(adaptador);
        spinnerPartner.setEnabled(partners.size() > 1);

        // Si ya había un pedido empezado, se vuelve a mostrar su partner.
        if (Carrito.activo()) {
            for (int i = 0; i < partners.size(); i++) {
                if (partners.get(i).id == Carrito.partnerId()) spinnerPartner.setSelection(i);
            }
        }
        spinnerPartner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> padre, View vista, int posicion, long id) {
                // Cambiar el partner de un pedido empezado conserva los artículos elegidos.
                if (Carrito.activo()) {
                    Datos.Opcion p = partners.get(posicion);
                    Carrito.empezar(p.id, p.nombre, hoy());
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> padre) {
            }
        });
    }

    private void mostrarCarrito() {
        numeroNuevo.setText(getString(R.string.nuevo_pedido, datos.siguientePedido()));
        if (Carrito.lineas().isEmpty()) {
            articulos.setText(R.string.pedido_sin_articulos);
            btnResumen.setVisibility(View.GONE);
        } else {
            articulos.setText(getString(R.string.pedido_articulos, Carrito.lineas().size(),
                    Carrito.unidades(), euros(Carrito.total() / 100.0)));
            btnResumen.setVisibility(View.VISIBLE);
        }
    }

    // Guarda la cabecera en el carrito y abre el catálogo para añadir artículos.
    private void elegirArticulos() {
        Datos.Opcion partner = (Datos.Opcion) spinnerPartner.getSelectedItem();
        if (partner == null) {
            Toast.makeText(this, R.string.sin_partners, Toast.LENGTH_LONG).show();
            return;
        }
        Carrito.empezar(partner.id, partner.nombre, hoy());
        startActivity(new Intent(this, Productos.class));
    }

    private void cancelar() {
        if (!Carrito.activo()) return;
        Carrito.vaciar();
        mostrarCarrito();
        Toast.makeText(this, R.string.pedido_cancelado, Toast.LENGTH_SHORT).show();
    }

    private void mostrarPedidos() {
        // Se borra solo la representación visual, NO los objetos guardados.
        lista.removeAllViews();
        total.setText(getString(R.string.total_pedidos, pedidos.size()));

        for (Pedido p : pedidos) {
            View fila = getLayoutInflater().inflate(R.layout.fila_pedido, lista, false);
            ((TextView) fila.findViewById(R.id.filaNumeroPedido)).setText(String.valueOf(p.numero));
            ((TextView) fila.findViewById(R.id.filaFechaPedido)).setText(p.fecha);
            ((TextView) fila.findViewById(R.id.filaPartnerPedido)).setText(p.partner);
            ((TextView) fila.findViewById(R.id.filaTotalPedido)).setText(euros(p.total));
            fila.setOnClickListener(v -> ficha(p));
            View opciones = fila.findViewById(R.id.filaOpcionesPedido);
            opciones.setOnClickListener(v -> opciones(v, p));
            lista.addView(fila);
        }
        if (pedidos.isEmpty()) {
            TextView vacio = new TextView(this);
            vacio.setText(R.string.sin_pedidos);
            vacio.setTextColor(ContextCompat.getColor(this, R.color.azul_oscuro));
            vacio.setBackgroundColor(ContextCompat.getColor(this, R.color.white));
            int margen = getResources().getDimensionPixelSize(R.dimen.margen_grande);
            vacio.setPadding(margen, margen, margen, margen);
            lista.addView(vacio);
        }
    }

    // Botón ⋯ de cada fila: menú con las opciones del pedido.
    private void opciones(View ancla, Pedido p) {
        PopupMenu popup = new PopupMenu(this, ancla);
        popup.getMenu().add(0, 1, 0, "Ver detalle");
        popup.getMenu().add(0, 2, 1, "Eliminar");
        popup.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 1) ficha(p);
            else confirmarEliminar(p);
            return true;
        });
        popup.show();
    }

    // Ficha del pedido: cabecera y, si tiene, las líneas con código, cantidad y precio.
    private void ficha(Pedido p) {
        StringBuilder texto = new StringBuilder();
        texto.append("Nº pedido: ").append(p.numero)
                .append("\nFecha: ").append(p.fecha)
                .append("\nComercial: ").append(datos.comercialDePedido(p.numero))
                .append("\nPartner: ").append(p.partner);
        ArrayList<String> lineas = datos.lineasPedido(p.numero);
        if (lineas.isEmpty()) {
            texto.append("\nDescripción: ").append(p.descripcion.isEmpty() ? "—" : p.descripcion);
        } else {
            texto.append("\n\nArtículos:");
            for (String linea : lineas) texto.append("\n").append(linea);
        }
        texto.append("\n\nTotal: ").append(euros(p.total));
        new AlertDialog.Builder(this).setTitle("Pedido #" + p.numero).setMessage(texto)
                .setNegativeButton("Eliminar", (d, w) -> confirmarEliminar(p))
                .setNeutralButton("Cerrar", null).show();
    }

    // Pedimos confirmación antes de borrar. Cancelar no altera la lista.
    private void confirmarEliminar(Pedido p) {
        new AlertDialog.Builder(this).setTitle("Eliminar pedido")
                .setMessage("¿Seguro que quieres eliminar el pedido #" + p.numero + " (" + p.nombre + ")?")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Eliminar", (d, w) -> {
                    boolean eliminado = datos.eliminarPedido(p.numero);
                    if (eliminado) {
                        RegistroCambios.registrar(this, "pedido", RegistroCambios.BAJA, p.numero, p.toJson());
                    }
                    datos.cargarPedidos(pedidos);
                    mostrarCarrito();
                    mostrarPedidos();
                    Toast.makeText(this, eliminado ? "Pedido eliminado" : "Pedido no disponible", Toast.LENGTH_SHORT).show();
                }).show();
    }

    // 249.9 -> "249,90 €"
    static String euros(double importe) {
        return String.format(ES, "%,.2f €", importe);
    }
}
