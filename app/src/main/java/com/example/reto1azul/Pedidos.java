package com.example.reto1azul;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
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

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

/** Pantalla de pedidos: registrar un pedido nuevo y consultar los ya registrados. */
public class Pedidos extends AppCompatActivity {
    private static final Locale ES = Locale.forLanguageTag("es-ES");
    // Mientras no haya conexión con la API, los pedidos nuevos se asignan a DecaSport.
    private static final String PARTNER_POR_DEFECTO = "DecaSport";

    private final ArrayList<Pedido> pedidos = new ArrayList<>();
    private SharedPreferences preferencias;
    private LinearLayout lista;
    private EditText nombre, descripcion, precio;
    private TextView total, numeroNuevo;
    private int siguienteNumero = 1;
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
        lista = findViewById(R.id.listaPedidos);
        total = findViewById(R.id.totalPedidos);
        numeroNuevo = findViewById(R.id.numeroNuevoPedido);
        nombre = findViewById(R.id.campoNombrePedido);
        descripcion = findViewById(R.id.campoDescripcionPedido);
        precio = findViewById(R.id.campoPrecioPedido);
        preferencias = getSharedPreferences("pedidos", MODE_PRIVATE);
        cargarPedidos();

        findViewById(R.id.btnLimpiarPedido).setOnClickListener(v -> limpiar());
        findViewById(R.id.btnConfirmarPedido).setOnClickListener(v -> confirmar());
        mostrarPedidos();
    }

    // La primera vez se crean datos de prueba. Después se leen los datos guardados.
    // Cuando exista la API REST, este método será el que pida los pedidos al servidor.
    private void cargarPedidos() {
        String json = preferencias.getString("lista", null);
        if (json == null) {
            pedidos.add(new Pedido(siguienteNumero++, "Equipación club", "Camisetas y pantalones",
                    "14/12/2026", "DecaSport", 249.90));
            pedidos.add(new Pedido(siguienteNumero++, "Zapatillas running", "Reposición de tallas",
                    "13/12/2026", "Nike", 89.95));
            pedidos.add(new Pedido(siguienteNumero++, "Balones entrenamiento", "Lote de 10 balones",
                    "12/12/2026", "Adidas", 159.00));
            guardarPedidos();
        } else {
            try {
                JSONArray array = new JSONArray(json);
                for (int i = 0; i < array.length(); i++) {
                    JSONObject p = array.getJSONObject(i);
                    pedidos.add(new Pedido(p.getInt("numero"), p.getString("nombre"),
                            p.getString("descripcion"), p.getString("fecha"),
                            p.getString("partner"), p.getDouble("total")));
                }
                siguienteNumero = preferencias.getInt("siguienteNumero", 1);
                for (Pedido p : pedidos) siguienteNumero = Math.max(siguienteNumero, p.numero + 1);
            } catch (JSONException e) {
                Toast.makeText(this, "No se pudieron leer los pedidos guardados", Toast.LENGTH_LONG).show();
            }
        }
    }

    // Igual que en Clientes: la lista se guarda como JSON en SharedPreferences.
    private void guardarPedidos() {
        try {
            JSONArray array = new JSONArray();
            for (Pedido p : pedidos) {
                JSONObject objeto = new JSONObject();
                objeto.put("numero", p.numero);
                objeto.put("nombre", p.nombre);
                objeto.put("descripcion", p.descripcion);
                objeto.put("fecha", p.fecha);
                objeto.put("partner", p.partner);
                objeto.put("total", p.total);
                array.put(objeto);
            }
            preferencias.edit().putString("lista", array.toString())
                    .putInt("siguienteNumero", siguienteNumero).apply();
        } catch (JSONException e) {
            Toast.makeText(this, "Error al guardar los pedidos", Toast.LENGTH_SHORT).show();
        }
    }

    private void mostrarPedidos() {
        // Se borra solo la representación visual, NO los objetos guardados.
        lista.removeAllViews();
        total.setText("Total de pedidos: " + pedidos.size());
        numeroNuevo.setText("Nuevo pedido #" + siguienteNumero);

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
            vacio.setText("No hay pedidos registrados");
            vacio.setTextColor(0xFF263B59);
            vacio.setBackgroundColor(0xFFFFFFFF);
            vacio.setPadding(16, 16, 16, 16);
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

    private void ficha(Pedido p) {
        String datos = "Nº pedido: " + p.numero + "\nNombre: " + p.nombre +
                "\nDescripción: " + (p.descripcion.isEmpty() ? "—" : p.descripcion) +
                "\nFecha: " + p.fecha + "\nPartner: " + p.partner + "\nTotal: " + euros(p.total);
        new AlertDialog.Builder(this).setTitle("Pedido #" + p.numero).setMessage(datos)
                .setNegativeButton("Eliminar", (d, w) -> confirmarEliminar(p))
                .setNeutralButton("Cerrar", null).show();
    }

    private void confirmar() {
        if (valor(nombre).isEmpty()) {
            nombre.setError("Campo obligatorio");
            nombre.requestFocus();
            return;
        }
        double importe;
        try {
            // Se admite tanto coma como punto decimal.
            importe = Double.parseDouble(valor(precio).replace(',', '.'));
        } catch (NumberFormatException e) {
            precio.setError("Precio no válido");
            precio.requestFocus();
            return;
        }
        if (importe <= 0) {
            precio.setError("El precio debe ser mayor que 0");
            precio.requestFocus();
            return;
        }

        String hoy = new SimpleDateFormat("dd/MM/yyyy", ES).format(new Date());
        Pedido nuevo = new Pedido(siguienteNumero++, valor(nombre), valor(descripcion),
                hoy, PARTNER_POR_DEFECTO, importe);
        pedidos.add(0, nuevo);
        guardarPedidos();
        RegistroCambios.registrar(this, "pedido", RegistroCambios.ALTA, nuevo.numero, nuevo.toJson());
        limpiar();
        mostrarPedidos();
        Toast.makeText(this, "Pedido #" + nuevo.numero + " registrado", Toast.LENGTH_SHORT).show();
    }

    private void limpiar() {
        for (EditText campo : new EditText[]{nombre, descripcion, precio}) {
            campo.setText("");
            campo.setError(null);
        }
        nombre.requestFocus();
    }

    // Pedimos confirmación antes de borrar. Cancelar no altera la lista.
    private void confirmarEliminar(Pedido p) {
        new AlertDialog.Builder(this).setTitle("Eliminar pedido")
                .setMessage("¿Seguro que quieres eliminar el pedido #" + p.numero + " (" + p.nombre + ")?")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Eliminar", (d, w) -> {
                    pedidos.remove(p);
                    guardarPedidos();
                    RegistroCambios.registrar(this, "pedido", RegistroCambios.BAJA, p.numero, p.toJson());
                    mostrarPedidos();
                    Toast.makeText(this, "Pedido eliminado", Toast.LENGTH_SHORT).show();
                }).show();
    }

    private String valor(EditText campo) {
        return campo.getText().toString().trim();
    }

    // 249.9 -> "249,90 €"
    private static String euros(double importe) {
        return String.format(ES, "%,.2f €", importe);
    }
}
