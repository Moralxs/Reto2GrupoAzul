package com.example.reto1azul;

import android.content.Context;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Datos de prueba para los pedidos mientras no estén la API REST y SQLite.
 * Cuando estén, basta con cambiar estos métodos para que lean de la base de datos.
 */
public final class DatosPrueba {
    private DatosPrueba() {}

    public static List<Articulo> articulos() {
        return Arrays.asList(
                new Articulo("BIC-001", "Bicicleta de Montaña DecaSport Pro", "Ciclismo", 599.99, 8, R.drawable.bici),
                new Articulo("BIC-002", "Casco de ciclismo", "Ciclismo", 39.90, 20, R.drawable.decasport),
                new Articulo("ZAP-001", "Zapatillas Deportivas DecaSport", "Calzado", 79.99, 25, R.drawable.images__1_),
                new Articulo("ZAP-002", "Zapatillas de running", "Calzado", 89.95, 15, R.drawable.images__1_),
                new Articulo("TEX-001", "Camiseta técnica", "Textil", 19.99, 50, R.drawable.decasport),
                new Articulo("TEX-002", "Pantalón corto deportivo", "Textil", 24.90, 40, R.drawable.decasport),
                new Articulo("BAL-001", "Balón de fútbol", "Balones", 15.90, 30, R.drawable.decasport)
        );
    }

    public static Articulo articulo(String codigo) {
        for (Articulo a : articulos()) if (a.codigo.equals(codigo)) return a;
        return null;
    }

    public static List<String> partners() {
        return Arrays.asList("DecaSport", "Nike", "Adidas", "Sport Center", "Fit Global", "Urban Sport");
    }

    // El comercial que ha iniciado sesión aparece el primero.
    public static List<String> comerciales(Context contexto) {
        List<String> lista = new ArrayList<>();
        String usuario = contexto.getSharedPreferences(MenuLateral.PREFS, Context.MODE_PRIVATE)
                .getString(MenuLateral.CLAVE_NOMBRE, null);
        if (usuario != null && !usuario.isEmpty()) lista.add(usuario);
        for (String c : new String[]{"Iker García", "Ane Martínez", "Mikel López"}) {
            if (!lista.contains(c)) lista.add(c);
        }
        return lista;
    }
}
