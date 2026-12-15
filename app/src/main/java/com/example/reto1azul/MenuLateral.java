package com.example.reto1azul;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.activity.ComponentActivity;
import androidx.activity.OnBackPressedCallback;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * Menú desplegable flotante, reutilizable en todas las pantallas.
 * Se añade solo encima del contenido de la Activity: basta con hacer
 * new MenuLateral(this) después de setContentView(...).
 */
public class MenuLateral {
    public static final String PREFS = "sesion";
    static final String CLAVE_ID = "usuario_sqlite_id";
    public static final String CLAVE_NOMBRE = "nombre_usuario";

    private static final int ANCHO_PANEL_DP = 240;
    private static final int DURACION_MS = 200;

    private final Activity activity;
    private final View raiz, fondo, panel, btnMenu;
    private final TextView tvSaludo;
    private final OnBackPressedCallback alVolver;
    private boolean abierto;

    public MenuLateral(Activity activity) {
        this.activity = activity;

        // Todas las pantallas internas crean el menú, así que aquí se protege toda la app:
        // sin sesión iniciada no se puede ver ninguna pantalla, solo el login.
        comprobarSesion(activity);

        // Añadimos el menú encima del contenido de la pantalla (sin tocar su layout).
        ViewGroup contenido = activity.findViewById(android.R.id.content);
        View existente = contenido.findViewById(R.id.menuRaiz);
        if (existente != null) {
            raiz = existente;
        } else {
            raiz = LayoutInflater.from(activity).inflate(R.layout.menu_lateral, contenido, false);
            contenido.addView(raiz);
        }

        fondo = raiz.findViewById(R.id.menuFondo);
        panel = raiz.findViewById(R.id.menuLateral);
        btnMenu = raiz.findViewById(R.id.btnMenu);
        tvSaludo = raiz.findViewById(R.id.tvSaludoMenu);

        ajustarBarrasDelSistema();
        actualizarSaludo();

        // Abrir/cerrar con ☰, tocando fuera del panel o con el botón atrás.
        btnMenu.setOnClickListener(v -> cambiar(!abierto));
        fondo.setOnClickListener(v -> cambiar(false));

        alVolver = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                cambiar(false);
            }
        };
        if (activity instanceof ComponentActivity) {
            ComponentActivity ca = (ComponentActivity) activity;
            ca.getOnBackPressedDispatcher().addCallback(ca, alVolver);
        }

        // Navegación
        View btnInicio = raiz.findViewById(R.id.btnInicio);
        btnInicio.setOnClickListener(v -> {
            if (!(activity instanceof MainActivity)) {
                Intent intent = new Intent(activity, MainActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                activity.startActivity(intent);
                activity.finish();
            } else {
                cambiar(false);
            }
        });

        irA(R.id.button6, Productos.class);
        irA(R.id.button, Agenda.class);
        if (new Datos(activity).puedeGestionarClientes()) {
            irA(R.id.button3, ClientesActivity.class);
            irA(R.id.btnExportar, Exportar.class);
        } else {
            // Un cliente no gestiona clientes ni envía los cambios a la delegación.
            raiz.findViewById(R.id.button3).setVisibility(View.GONE);
            raiz.findViewById(R.id.btnExportar).setVisibility(View.GONE);
        }
        irA(R.id.button2, Pedidos.class);

        // Cerrar sesión: borra el usuario y vuelve a la pantalla de inicio de sesión.
        raiz.findViewById(R.id.btnCerrarSesion).setOnClickListener(v -> {
            activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit().remove(CLAVE_NOMBRE).remove(CLAVE_ID).apply();
            // El pedido a medias era del usuario que sale: no debe verlo el siguiente.
            Carrito.vaciar();
            Intent intent = new Intent(activity, Iniciarsesion.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            activity.startActivity(intent);
            activity.finish();
        });
    }

    private void irA(int idBoton, Class<? extends Activity> destino) {
        raiz.findViewById(idBoton).setOnClickListener(v -> {
            if (!destino.isInstance(activity)) {
                activity.startActivity(new Intent(activity, destino));
            }
            cambiar(false);
        });
    }

    // Deja el botón ☰ y el panel por debajo/dentro de las barras del sistema.
    private void ajustarBarrasDelSistema() {
        ViewCompat.setOnApplyWindowInsetsListener(raiz, (v, insets) -> {
            Insets barras = insets.getInsets(WindowInsetsCompat.Type.systemBars());

            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) btnMenu.getLayoutParams();
            lp.topMargin = dp(8) + barras.top;
            lp.leftMargin = dp(8) + barras.left;
            btnMenu.setLayoutParams(lp);

            panel.setPadding(dp(12) + barras.left, dp(64) + barras.top, dp(12), dp(16) + barras.bottom);
            return insets;
        });
        ViewCompat.requestApplyInsets(raiz);
    }

    // Si no hay usuario guardado (nadie ha iniciado sesión o se ha cerrado), se va al login.
    // CLEAR_TASK borra las pantallas anteriores: con el botón atrás no se puede volver a ellas.
    private static void comprobarSesion(Activity activity) {
        if (!Datos.sesionActiva(activity)) {
            Intent login = new Intent(activity, Iniciarsesion.class);
            login.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            activity.startActivity(login);
            activity.finish();
        }
    }

    // El nombre se guarda al iniciar sesión, así se ve igual en todas las pantallas.
    private void actualizarSaludo() {
        String nombre = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(CLAVE_NOMBRE, null);
        if (nombre != null && !nombre.isEmpty()) {
            tvSaludo.setText("Hola, " + nombre);
            tvSaludo.setVisibility(View.VISIBLE);
        } else {
            tvSaludo.setVisibility(View.GONE);
        }
    }

    private int dp(int valor) {
        return Math.round(valor * activity.getResources().getDisplayMetrics().density);
    }

    private void cambiar(boolean abrir) {
        if (abierto == abrir) return;
        abierto = abrir;
        alVolver.setEnabled(abrir);

        if (abrir) {
            actualizarSaludo();
            fondo.setAlpha(0f);
            fondo.setVisibility(View.VISIBLE);
            fondo.animate().alpha(1f).setDuration(DURACION_MS).start();

            panel.setTranslationX(-dp(ANCHO_PANEL_DP));
            panel.setVisibility(View.VISIBLE);
            panel.animate().translationX(0f).setDuration(DURACION_MS).start();
        } else {
            fondo.animate().alpha(0f).setDuration(DURACION_MS)
                    .withEndAction(() -> {
                        if (!abierto) fondo.setVisibility(View.GONE);
                    }).start();
            panel.animate().translationX(-dp(ANCHO_PANEL_DP)).setDuration(DURACION_MS)
                    .withEndAction(() -> {
                        if (!abierto) panel.setVisibility(View.GONE);
                    }).start();
        }
    }

    // Ya no se usa (el menú se abre con ☰). Se deja vacío para no romper las
    // Activities que todavía llamen a este método.
    public void procesarRaton(MotionEvent event) {
    }
}