package com.example.reto1azul;

import android.app.Activity;
import android.content.Intent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

/** Controlador reutilizable del menú: evita duplicar la lógica en cada pantalla. */
public class MenuLateral {
    private final Activity activity;
    private final View menu, opciones;
    private boolean abierto;

    public MenuLateral(Activity activity) {
        this.activity = activity;
        menu = activity.findViewById(R.id.menuLateral);
        opciones = activity.findViewById(R.id.opcionesMenu);

        if (menu == null || opciones == null) return;

        // En una pantalla táctil se abre o se cierra mediante el botón.
        View btnMenu = activity.findViewById(R.id.btnMenu);
        if (btnMenu != null) {
            btnMenu.setOnClickListener(v -> cambiar(!abierto));
        }

        View btnInicio = activity.findViewById(R.id.btnInicio);
        if (btnInicio != null) {
            btnInicio.setOnClickListener(v -> {
                if (!(activity instanceof MainActivity)) {
                    Intent intent = new Intent(activity, MainActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    activity.startActivity(intent);
                    activity.finish();
                } else cambiar(false);
            });
        }

        View btnProductos = activity.findViewById(R.id.button6);
        if (btnProductos != null) {
            btnProductos.setOnClickListener(v -> {
                if (!(activity instanceof Productos)) {
                    activity.startActivity(new Intent(activity, Productos.class));
                    cambiar(false);
                } else cambiar(false);
            });
        }

        View btnAgenda = activity.findViewById(R.id.button);
        if (btnAgenda != null) {
            btnAgenda.setOnClickListener(v -> {
                if (!(activity instanceof Agenda)) {
                    activity.startActivity(new Intent(activity, Agenda.class));
                    cambiar(false);
                } else cambiar(false);
            });
        }

        View btnClientes = activity.findViewById(R.id.button3);
        if (btnClientes != null) {
            btnClientes.setOnClickListener(v -> {
                if (!(activity instanceof ClientesActivity)) {
                    activity.startActivity(new Intent(activity, ClientesActivity.class));
                    cambiar(false);
                } else cambiar(false);
            });
        }

        View btnPedidos = activity.findViewById(R.id.button2);
        if (btnPedidos != null) {
            btnPedidos.setOnClickListener(v ->
                Toast.makeText(activity, "Sección de pedidos pendiente de implementar", Toast.LENGTH_SHORT).show());
        }
    }

    // Convertimos dp a píxeles para conservar el ancho en cualquier pantalla.
    private int dp(int valor) {
        return Math.round(valor * activity.getResources().getDisplayMetrics().density);
    }

    private void cambiar(boolean abrir) {
        if (opciones == null || menu == null) return;
        if (abierto == abrir) return;
        abierto = abrir;
        opciones.setVisibility(abrir ? View.VISIBLE : View.GONE);
        ViewGroup.LayoutParams params = menu.getLayoutParams();
        params.width = dp(abrir ? 150 : 48);
        menu.setLayoutParams(params);
    }

    // La Activity recibe el movimiento del ratón incluso encima de los botones.
    // Si sale del área del menú, se vuelve a esconder automáticamente.
    public void procesarRaton(MotionEvent event) {
        if (menu == null) return;
        int accion = event.getActionMasked();
        if (accion == MotionEvent.ACTION_HOVER_EXIT) {
            cambiar(false);
        } else if (accion == MotionEvent.ACTION_HOVER_MOVE || accion == MotionEvent.ACTION_HOVER_ENTER) {
            int[] posicion = new int[2];
            menu.getLocationOnScreen(posicion);
            float x = event.getRawX() - posicion[0];
            cambiar(x >= 0 && x < dp(abierto ? 150 : 48));
        }
    }
}
