package com.example.reto1azul;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pantalla de pedidos: prepara el pedido (partner, comercial, fecha y artículos)
 * y muestra los pedidos ya registrados. El pedido se confirma en ResumenPedido.
 */
public class Pedidos extends AppCompatActivity {
    private AlmacenPedidos.EnCurso pedido;
    private LinearLayout listaLineas, listaPedidos;
    private TextView sinLineas, total, totalCabecera, numeroNuevo, fecha;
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
        // El pedido en curso vive fuera de la Activity: no se pierde al girar ni al navegar.
        pedido = AlmacenPedidos.enCurso(this);

        listaLineas = findViewById(R.id.listaLineas);
        listaPedidos = findViewById(R.id.listaPedidos);
        sinLineas = findViewById(R.id.txtSinLineas);
        total = findViewById(R.id.txtTotalPedido);
        totalCabecera = findViewById(R.id.totalPedidos);
        numeroNuevo = findViewById(R.id.numeroNuevoPedido);
        fecha = findViewById(R.id.txtFechaPedido);

        prepararSelector(findViewById(R.id.spPartner), DatosPrueba.partners(), true);
        prepararSelector(findViewById(R.id.spComercial), DatosPrueba.comerciales(this), false);

        findViewById(R.id.btnAnadirArticulo).setOnClickListener(v -> elegirArticulo());
        findViewById(R.id.btnLimpiarPedido).setOnClickListener(v -> limpiar());
        findViewById(R.id.btnRevisarPedido).setOnClickListener(v -> revisar());
    }

    // Al volver del resumen (pedido confirmado) se refresca todo.
    @Override
    protected void onResume() {
        super.onResume();
        fecha.setText(AlmacenPedidos.hoy());
        mostrarLineas();
        mostrarPedidos();
    }

    // Spinner de partner o comercial: recupera la opción guardada y guarda cada cambio.
    private void prepararSelector(Spinner selector, List<String> opciones, boolean esPartner) {
        ArrayAdapter<String> adaptador = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, opciones);
        adaptador.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        selector.setAdapter(adaptador);

        String guardado = esPartner ? pedido.partner : pedido.comercial;
        int posicion = guardado == null ? 0 : Math.max(0, opciones.indexOf(guardado));
        selector.setSelection(posicion);
        if (esPartner) pedido.partner = opciones.get(posicion);
        else pedido.comercial = opciones.get(posicion);
        AlmacenPedidos.guardarEnCurso(this);

        selector.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> padre, View vista, int pos, long id) {
                if (esPartner) pedido.partner = opciones.get(pos);
                else pedido.comercial = opciones.get(pos);
                AlmacenPedidos.guardarEnCurso(Pedidos.this);
            }

            @Override
            public void onNothingSelected(AdapterView<?> padre) {}
        });
    }

    // ---------- Líneas del pedido en curso ----------

    private void mostrarLineas() {
        listaLineas.removeAllViews();
        for (LineaPedido linea : pedido.lineas) {
            View fila = getLayoutInflater().inflate(R.layout.fila_linea_pedido, listaLineas, false);
            Articulo articulo = DatosPrueba.articulo(linea.codigo);
            ImageView imagen = fila.findViewById(R.id.imgLinea);
            imagen.setImageResource(articulo != null ? articulo.imagen : R.drawable.decasport);
            ((TextView) fila.findViewById(R.id.txtNombreLinea)).setText(linea.nombre);
            ((TextView) fila.findViewById(R.id.txtDetalleLinea)).setText(getString(
                    R.string.pedidos_linea_detalle, linea.codigo, AlmacenPedidos.euros(linea.precio)));
            ((TextView) fila.findViewById(R.id.txtSubtotalLinea)).setText(AlmacenPedidos.euros(linea.subtotal()));
            ((TextView) fila.findViewById(R.id.txtCantidadLinea)).setText(String.valueOf(linea.cantidad));

            int maximo = articulo != null ? articulo.existencias : Integer.MAX_VALUE;
            View menos = fila.findViewById(R.id.btnMenosLinea);
            View mas = fila.findViewById(R.id.btnMasLinea);
            menos.setEnabled(linea.cantidad > 1);
            menos.setAlpha(linea.cantidad > 1 ? 1f : 0.3f);
            mas.setEnabled(linea.cantidad < maximo);
            mas.setAlpha(linea.cantidad < maximo ? 1f : 0.3f);

            menos.setOnClickListener(v -> cambiarCantidad(linea, linea.cantidad - 1));
            mas.setOnClickListener(v -> cambiarCantidad(linea, linea.cantidad + 1));
            fila.findViewById(R.id.btnQuitarLinea).setOnClickListener(v -> {
                pedido.lineas.remove(linea);
                guardarYMostrar();
            });
            listaLineas.addView(fila);
        }
        sinLineas.setVisibility(pedido.lineas.isEmpty() ? View.VISIBLE : View.GONE);
        total.setText(AlmacenPedidos.euros(pedido.total()));
    }

    private void cambiarCantidad(LineaPedido linea, int cantidad) {
        Articulo articulo = DatosPrueba.articulo(linea.codigo);
        int maximo = articulo != null ? articulo.existencias : Integer.MAX_VALUE;
        if (cantidad < 1) return;
        if (cantidad > maximo) {
            Toast.makeText(this, getString(R.string.pedidos_maximo_stock, maximo), Toast.LENGTH_SHORT).show();
            return;
        }
        linea.cantidad = cantidad;
        guardarYMostrar();
    }

    private void guardarYMostrar() {
        AlmacenPedidos.guardarEnCurso(this);
        mostrarLineas();
    }

    // Selector de artículos agrupados por tipo.
    private void elegirArticulo() {
        Map<String, List<Articulo>> porTipo = new LinkedHashMap<>();
        for (Articulo a : DatosPrueba.articulos()) {
            if (!porTipo.containsKey(a.tipo)) porTipo.put(a.tipo, new ArrayList<>());
            porTipo.get(a.tipo).add(a);
        }

        LinearLayout contenido = new LinearLayout(this);
        contenido.setOrientation(LinearLayout.VERTICAL);
        contenido.setBackgroundColor(getColor(R.color.decasport_fondo));
        contenido.setPadding(0, 0, 0, dp(8));
        ScrollView desplazable = new ScrollView(this);
        desplazable.addView(contenido);

        AlertDialog dialogo = new AlertDialog.Builder(this)
                .setTitle(R.string.pedidos_elegir_articulo)
                .setView(desplazable)
                .setNegativeButton(R.string.pedidos_cancelar, null)
                .create();

        for (Map.Entry<String, List<Articulo>> grupo : porTipo.entrySet()) {
            TextView cabecera = (TextView) getLayoutInflater()
                    .inflate(R.layout.fila_tipo_articulo, contenido, false);
            cabecera.setText(grupo.getKey());
            contenido.addView(cabecera);

            for (Articulo a : grupo.getValue()) {
                View fila = getLayoutInflater().inflate(R.layout.fila_articulo, contenido, false);
                ((ImageView) fila.findViewById(R.id.imgArticulo)).setImageResource(a.imagen);
                ((TextView) fila.findViewById(R.id.txtNombreArticulo)).setText(a.nombre);
                ((TextView) fila.findViewById(R.id.txtDetalleArticulo)).setText(
                        getString(R.string.pedidos_articulo_detalle, a.codigo, a.existencias));
                ((TextView) fila.findViewById(R.id.txtPrecioArticulo)).setText(AlmacenPedidos.euros(a.precio));
                fila.setOnClickListener(v -> {
                    dialogo.dismiss();
                    pedirCantidad(a);
                });
                contenido.addView(fila);
            }
        }
        dialogo.show();
    }

    private void pedirCantidad(Articulo articulo) {
        LineaPedido existente = pedido.linea(articulo.codigo);
        int yaEnPedido = existente != null ? existente.cantidad : 0;
        int disponible = articulo.existencias - yaEnPedido;
        if (disponible <= 0) {
            Toast.makeText(this, R.string.pedidos_sin_stock, Toast.LENGTH_SHORT).show();
            return;
        }

        EditText cantidad = new EditText(this);
        cantidad.setInputType(InputType.TYPE_CLASS_NUMBER);
        cantidad.setText("1");
        cantidad.setSelectAllOnFocus(true);
        cantidad.setHint(getString(R.string.pedidos_cantidad, disponible));
        FrameLayout marco = new FrameLayout(this);
        marco.setPadding(dp(20), dp(8), dp(20), 0);
        marco.addView(cantidad);

        AlertDialog dialogo = new AlertDialog.Builder(this)
                .setTitle(articulo.nombre)
                .setMessage(getString(R.string.pedidos_cantidad, disponible))
                .setView(marco)
                .setNegativeButton(R.string.pedidos_cancelar, null)
                .setPositiveButton(R.string.pedidos_anadir, null)
                .create();
        dialogo.show();
        // Listener después de show para que un error no cierre el diálogo.
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            int unidades;
            try {
                unidades = Integer.parseInt(cantidad.getText().toString().trim());
            } catch (NumberFormatException e) {
                unidades = 0;
            }
            if (unidades < 1 || unidades > disponible) {
                cantidad.setError(getString(R.string.pedidos_cantidad_invalida, disponible));
                return;
            }
            // Si el artículo ya estaba en el pedido se suman las unidades.
            if (existente != null) existente.cantidad += unidades;
            else pedido.lineas.add(new LineaPedido(articulo.codigo, articulo.nombre, articulo.precio, unidades));
            guardarYMostrar();
            dialogo.dismiss();
        });
    }

    private void limpiar() {
        if (pedido.lineas.isEmpty()) return;
        new AlertDialog.Builder(this).setTitle(R.string.pedidos_limpiar_titulo)
                .setMessage(R.string.pedidos_limpiar_mensaje)
                .setNegativeButton(R.string.pedidos_cancelar, null)
                .setPositiveButton(R.string.pedidos_limpiar, (d, w) -> {
                    AlmacenPedidos.vaciarEnCurso(this);
                    mostrarLineas();
                }).show();
    }

    private void revisar() {
        if (pedido.lineas.isEmpty()) {
            Toast.makeText(this, R.string.pedidos_falta_articulo, Toast.LENGTH_SHORT).show();
            return;
        }
        startActivity(new Intent(this, ResumenPedido.class));
    }

    // ---------- Pedidos registrados ----------

    private void mostrarPedidos() {
        List<Pedido> pedidos = AlmacenPedidos.confirmados(this);
        listaPedidos.removeAllViews();
        totalCabecera.setText(getString(R.string.pedidos_total_cabecera, pedidos.size()));
        numeroNuevo.setText(getString(R.string.pedidos_nuevo, AlmacenPedidos.siguienteNumero(this)));

        for (Pedido p : pedidos) {
            View fila = getLayoutInflater().inflate(R.layout.fila_pedido, listaPedidos, false);
            ((TextView) fila.findViewById(R.id.filaNumeroPedido)).setText(String.valueOf(p.numero));
            ((TextView) fila.findViewById(R.id.filaFechaPedido)).setText(p.fecha);
            ((TextView) fila.findViewById(R.id.filaPartnerPedido)).setText(p.partner);
            ((TextView) fila.findViewById(R.id.filaTotalPedido)).setText(AlmacenPedidos.euros(p.total()));
            fila.setOnClickListener(v -> ficha(p));
            fila.findViewById(R.id.filaOpcionesPedido).setOnClickListener(v -> opciones(v, p));
            listaPedidos.addView(fila);
        }
        if (pedidos.isEmpty()) {
            TextView vacio = new TextView(this);
            vacio.setText(R.string.pedidos_vacio);
            vacio.setTextColor(getColor(R.color.decasport_azul_oscuro));
            vacio.setBackgroundColor(getColor(R.color.white));
            vacio.setPadding(dp(12), dp(12), dp(12), dp(12));
            listaPedidos.addView(vacio);
        }
    }

    // Botón ⋯ de cada fila: menú con las opciones del pedido.
    private void opciones(View ancla, Pedido p) {
        PopupMenu popup = new PopupMenu(this, ancla);
        popup.getMenu().add(0, 1, 0, R.string.pedidos_ver_detalle);
        popup.getMenu().add(0, 2, 1, R.string.pedidos_eliminar);
        popup.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 1) ficha(p);
            else confirmarEliminar(p);
            return true;
        });
        popup.show();
    }

    private void ficha(Pedido p) {
        StringBuilder datos = new StringBuilder()
                .append(getString(R.string.pedidos_fecha)).append(": ").append(p.fecha)
                .append("\n").append(getString(R.string.resumen_partner)).append(": ").append(p.partner)
                .append("\n").append(getString(R.string.resumen_comercial)).append(": ").append(p.comercial.isEmpty() ? "—" : p.comercial)
                .append("\n");
        for (LineaPedido l : p.lineas) {
            datos.append("\n").append(l.codigo).append("  ").append(l.nombre)
                    .append("\n   ").append(l.cantidad).append(" x ").append(AlmacenPedidos.euros(l.precio))
                    .append(" = ").append(AlmacenPedidos.euros(l.subtotal()));
        }
        datos.append("\n\n").append(getString(R.string.pedidos_total)).append(": ")
                .append(AlmacenPedidos.euros(p.total()));
        new AlertDialog.Builder(this).setTitle(getString(R.string.pedidos_detalle_titulo, p.numero))
                .setMessage(datos.toString())
                .setNegativeButton(R.string.pedidos_eliminar, (d, w) -> confirmarEliminar(p))
                .setNeutralButton(R.string.pedidos_cerrar, null).show();
    }

    // Pedimos confirmación antes de borrar. Cancelar no altera la lista.
    private void confirmarEliminar(Pedido p) {
        new AlertDialog.Builder(this).setTitle(R.string.pedidos_eliminar_titulo)
                .setMessage(getString(R.string.pedidos_eliminar_mensaje, p.numero, p.partner))
                .setNegativeButton(R.string.pedidos_cancelar, null)
                .setPositiveButton(R.string.pedidos_eliminar, (d, w) -> {
                    AlmacenPedidos.eliminar(this, p.numero);
                    mostrarPedidos();
                    Toast.makeText(this, R.string.pedidos_eliminado, Toast.LENGTH_SHORT).show();
                }).show();
    }

    private int dp(int valor) {
        return Math.round(valor * getResources().getDisplayMetrics().density);
    }
}
