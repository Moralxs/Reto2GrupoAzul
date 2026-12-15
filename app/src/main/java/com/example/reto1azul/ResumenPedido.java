package com.example.reto1azul;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/** Resumen del pedido en curso antes de confirmarlo. */
public class ResumenPedido extends AppCompatActivity {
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

        findViewById(R.id.btnEditarPedido).setOnClickListener(v -> finish());
        findViewById(R.id.btnConfirmarPedido).setOnClickListener(v -> confirmar());
    }

    // Se rellena en onResume para que siempre refleje el pedido guardado.
    @Override
    protected void onResume() {
        super.onResume();
        AlmacenPedidos.EnCurso pedido = AlmacenPedidos.enCurso(this);
        if (pedido.lineas.isEmpty()) {
            // Nada que resumir (p. ej. se confirmó o se vació desde otra pantalla).
            finish();
            return;
        }

        ((TextView) findViewById(R.id.totalPedidos)).setText(getString(
                R.string.pedidos_total_cabecera, AlmacenPedidos.confirmados(this).size()));
        ((TextView) findViewById(R.id.resNumero)).setText("#" + AlmacenPedidos.siguienteNumero(this));
        ((TextView) findViewById(R.id.resFecha)).setText(AlmacenPedidos.hoy());
        ((TextView) findViewById(R.id.resComercial)).setText(pedido.comercial);
        ((TextView) findViewById(R.id.resPartner)).setText(pedido.partner);

        LinearLayout lineas = findViewById(R.id.resLineas);
        lineas.removeAllViews();
        for (LineaPedido l : pedido.lineas) {
            View fila = getLayoutInflater().inflate(R.layout.fila_resumen_linea, lineas, false);
            ((TextView) fila.findViewById(R.id.resLineaCodigo)).setText(l.codigo);
            ((TextView) fila.findViewById(R.id.resLineaNombre)).setText(l.nombre);
            ((TextView) fila.findViewById(R.id.resLineaCantidad)).setText(String.valueOf(l.cantidad));
            ((TextView) fila.findViewById(R.id.resLineaPrecio)).setText(AlmacenPedidos.euros(l.precio));
            ((TextView) fila.findViewById(R.id.resLineaSubtotal)).setText(AlmacenPedidos.euros(l.subtotal()));
            lineas.addView(fila);
        }
        ((TextView) findViewById(R.id.resTotal)).setText(AlmacenPedidos.euros(pedido.total()));
    }

    private void confirmar() {
        Pedido nuevo = AlmacenPedidos.confirmarEnCurso(this);
        Toast.makeText(this, getString(R.string.resumen_confirmado, nuevo.numero), Toast.LENGTH_SHORT).show();
        finish(); // vuelve a Pedidos, que se refresca en onResume
    }
}
