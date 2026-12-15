package com.example.reto1azul;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Guarda los pedidos confirmados y el pedido que se está preparando.
 * De momento usa SharedPreferences con JSON (igual que Clientes); cuando esté SQLite
 * solo hay que cambiar esta clase, las pantallas no se tocan.
 *
 * El pedido en curso se guarda en cada cambio, así no se pierde al cambiar de
 * pantalla, al girar el móvil ni aunque Android cierre la app.
 */
public final class AlmacenPedidos {
    private static final String PREFS = "pedidos";
    private static final String CLAVE_CONFIRMADOS = "confirmados";
    private static final String CLAVE_SIGUIENTE = "siguienteNumero";
    private static final String CLAVE_EN_CURSO = "en_curso";
    public static final Locale ES = Locale.forLanguageTag("es-ES");

    private AlmacenPedidos() {}

    // ---------- Pedido en curso (carrito) ----------

    /** Estado del pedido que se está preparando. */
    public static class EnCurso {
        public String partner, comercial;
        public final List<LineaPedido> lineas = new ArrayList<>();

        public double total() {
            double total = 0;
            for (LineaPedido l : lineas) total += l.subtotal();
            return total;
        }

        public LineaPedido linea(String codigo) {
            for (LineaPedido l : lineas) if (l.codigo.equals(codigo)) return l;
            return null;
        }
    }

    private static EnCurso enCurso;

    public static EnCurso enCurso(Context contexto) {
        if (enCurso == null) {
            enCurso = new EnCurso();
            String json = prefs(contexto).getString(CLAVE_EN_CURSO, null);
            if (json != null) {
                try {
                    JSONObject o = new JSONObject(json);
                    enCurso.partner = o.optString("partner", null);
                    enCurso.comercial = o.optString("comercial", null);
                    enCurso.lineas.addAll(lineasDesdeJson(o.optJSONArray("lineas")));
                } catch (JSONException ignorado) {
                    // Si el JSON está dañado se empieza un pedido vacío.
                }
            }
        }
        return enCurso;
    }

    public static void guardarEnCurso(Context contexto) {
        if (enCurso == null) return;
        try {
            JSONObject o = new JSONObject();
            o.put("partner", enCurso.partner);
            o.put("comercial", enCurso.comercial);
            o.put("lineas", lineasAJson(enCurso.lineas));
            prefs(contexto).edit().putString(CLAVE_EN_CURSO, o.toString()).apply();
        } catch (JSONException ignorado) {
        }
    }

    /** Vacía las líneas del pedido en curso (mantiene partner y comercial elegidos). */
    public static void vaciarEnCurso(Context contexto) {
        enCurso(contexto).lineas.clear();
        guardarEnCurso(contexto);
    }

    // ---------- Pedidos confirmados ----------

    public static List<Pedido> confirmados(Context contexto) {
        SharedPreferences p = prefs(contexto);
        String json = p.getString(CLAVE_CONFIRMADOS, null);
        List<Pedido> lista = new ArrayList<>();
        if (json == null) {
            lista = pedidosDePrueba();
            guardarConfirmados(contexto, lista, lista.size() + 1);
            return lista;
        }
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject o = array.getJSONObject(i);
                lista.add(new Pedido(o.getInt("numero"), o.getString("fecha"),
                        o.getString("partner"), o.optString("comercial", ""),
                        lineasDesdeJson(o.optJSONArray("lineas"))));
            }
        } catch (JSONException ignorado) {
        }
        return lista;
    }

    public static int siguienteNumero(Context contexto) {
        int siguiente = prefs(contexto).getInt(CLAVE_SIGUIENTE, 1);
        for (Pedido p : confirmados(contexto)) siguiente = Math.max(siguiente, p.numero + 1);
        return siguiente;
    }

    /** Convierte el pedido en curso en un pedido confirmado y vacía el carrito. */
    public static Pedido confirmarEnCurso(Context contexto) {
        EnCurso actual = enCurso(contexto);
        List<Pedido> lista = confirmados(contexto);
        int numero = siguienteNumero(contexto);
        Pedido nuevo = new Pedido(numero, hoy(), actual.partner, actual.comercial,
                new ArrayList<>(actual.lineas));
        lista.add(0, nuevo);
        guardarConfirmados(contexto, lista, numero + 1);
        vaciarEnCurso(contexto);
        return nuevo;
    }

    public static void eliminar(Context contexto, int numero) {
        List<Pedido> lista = confirmados(contexto);
        for (int i = 0; i < lista.size(); i++) {
            if (lista.get(i).numero == numero) {
                lista.remove(i);
                break;
            }
        }
        // El número siguiente no baja: los números de pedido no se reutilizan.
        guardarConfirmados(contexto, lista, siguienteNumero(contexto));
    }

    // ---------- Utilidades ----------

    public static String hoy() {
        return new SimpleDateFormat("dd/MM/yyyy", ES).format(new Date());
    }

    // 249.9 -> "249,90 €"
    public static String euros(double importe) {
        return String.format(ES, "%,.2f €", importe);
    }

    private static List<Pedido> pedidosDePrueba() {
        List<Pedido> lista = new ArrayList<>();
        List<LineaPedido> l1 = new ArrayList<>();
        l1.add(new LineaPedido("TEX-001", "Camiseta técnica", 19.99, 10));
        l1.add(new LineaPedido("TEX-002", "Pantalón corto deportivo", 24.90, 2));
        lista.add(new Pedido(1, "14/12/2026", "DecaSport", "Iker García", l1));
        List<LineaPedido> l2 = new ArrayList<>();
        l2.add(new LineaPedido("ZAP-002", "Zapatillas de running", 89.95, 1));
        lista.add(new Pedido(2, "13/12/2026", "Nike", "Ane Martínez", l2));
        List<LineaPedido> l3 = new ArrayList<>();
        l3.add(new LineaPedido("BAL-001", "Balón de fútbol", 15.90, 10));
        lista.add(new Pedido(3, "12/12/2026", "Adidas", "Mikel López", l3));
        return lista;
    }

    private static void guardarConfirmados(Context contexto, List<Pedido> lista, int siguiente) {
        try {
            JSONArray array = new JSONArray();
            for (Pedido p : lista) {
                JSONObject o = new JSONObject();
                o.put("numero", p.numero);
                o.put("fecha", p.fecha);
                o.put("partner", p.partner);
                o.put("comercial", p.comercial);
                o.put("lineas", lineasAJson(p.lineas));
                o.put("total", p.total());
                array.put(o);
            }
            prefs(contexto).edit().putString(CLAVE_CONFIRMADOS, array.toString())
                    .putInt(CLAVE_SIGUIENTE, siguiente).apply();
        } catch (JSONException ignorado) {
        }
    }

    private static JSONArray lineasAJson(List<LineaPedido> lineas) throws JSONException {
        JSONArray array = new JSONArray();
        for (LineaPedido l : lineas) {
            JSONObject o = new JSONObject();
            o.put("codigo", l.codigo);
            o.put("nombre", l.nombre);
            o.put("precio", l.precio);
            o.put("cantidad", l.cantidad);
            array.put(o);
        }
        return array;
    }

    private static List<LineaPedido> lineasDesdeJson(JSONArray array) throws JSONException {
        List<LineaPedido> lineas = new ArrayList<>();
        if (array == null) return lineas;
        for (int i = 0; i < array.length(); i++) {
            JSONObject o = array.getJSONObject(i);
            lineas.add(new LineaPedido(o.getString("codigo"), o.getString("nombre"),
                    o.getDouble("precio"), o.getInt("cantidad")));
        }
        return lineas;
    }

    private static SharedPreferences prefs(Context contexto) {
        return contexto.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
