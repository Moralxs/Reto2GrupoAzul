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

        // En una pantalla táctil se abre o se cierra mediante el botón.
        activity.findViewById(R.id.btnMenu).setOnClickListener(v -> cambiar(!abierto));
        activity.findViewById(R.id.btnInicio).setOnClickListener(v -> {
            if (!(activity instanceof MainActivity)) activity.finish();
            else cambiar(false);
        });
        activity.findViewById(R.id.button3).setOnClickListener(v -> {
            if (!(activity instanceof ClientesActivity)) {
                activity.startActivity(new Intent(activity, ClientesActivity.class));
                cambiar(false);
            } else cambiar(false);
        });
        // Las otras pantallas todavía no existen en el proyecto original.
        for (int id : new int[]{R.id.button6, R.id.button, R.id.button2}) {
            activity.findViewById(id).setOnClickListener(v ->
                Toast.makeText(activity, "Sección pendiente de implementar", Toast.LENGTH_SHORT).show());
        }
    }

    // Convertimos dp a píxeles para conservar el ancho en cualquier pantalla.
    private int dp(int valor) {
        return Math.round(valor * activity.getResources().getDisplayMetrics().density);
    }

    private void cambiar(boolean abrir) {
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
