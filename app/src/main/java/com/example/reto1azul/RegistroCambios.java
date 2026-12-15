package com.example.reto1azul;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Historial de cambios de la aplicación (altas, modificaciones y bajas).
 * Cada pantalla llama a registrar(...) después de guardar sus datos, y la
 * pantalla Exportar convierte este historial en un JSON y un CSV.
 *
 * Se guarda como JSON en SharedPreferences, igual que clientes y pedidos.
 */
public final class RegistroCambios {
    public static final String ALTA = "alta";
    public static final String MODIFICACION = "modificacion";
    public static final String BAJA = "baja";

    private static final String PREFS = "registro_cambios";
    private static final String CLAVE = "cambios";
    private static final char SEPARADOR_CSV = ';'; // Excel en español espera ';'

    private RegistroCambios() {}

    /** Apunta un alta o una baja con los datos del objeto afectado. */
    public static void registrar(Context contexto, String entidad, String accion,
                                 Object id, JSONObject datos) {
        try {
            JSONObject cambio = new JSONObject();
            cambio.put("fecha", ahora("yyyy-MM-dd'T'HH:mm:ssXXX"));
            cambio.put("usuario", usuario(contexto));
            cambio.put("entidad", entidad);
            cambio.put("accion", accion);
            cambio.put("id", id == null ? "" : String.valueOf(id));
            cambio.put("datos", datos == null ? new JSONObject() : datos);
            guardar(contexto, cambio);
        } catch (JSONException e) {
            // Un fallo del registro no debe impedir que la pantalla guarde sus datos.
        }
    }

    /** Apunta una modificación guardando cómo estaba antes y cómo queda después. */
    public static void registrarModificacion(Context contexto, String entidad, Object id,
                                             JSONObject antes, JSONObject despues) {
        if (antes.toString().equals(despues.toString())) return; // no ha cambiado nada
        try {
            JSONObject datos = new JSONObject();
            datos.put("antes", antes);
            datos.put("despues", despues);
            registrar(contexto, entidad, MODIFICACION, id, datos);
        } catch (JSONException e) {
            // Igual que arriba: se ignora para no romper la pantalla.
        }
    }

    /** Todos los cambios, del más antiguo al más reciente. */
    public static synchronized List<JSONObject> obtener(Context contexto) {
        List<JSONObject> resultado = new ArrayList<>();
        JSONArray array = leer(contexto);
        for (int i = 0; i < array.length(); i++) {
            JSONObject cambio = array.optJSONObject(i);
            if (cambio != null) resultado.add(cambio);
        }
        return resultado;
    }

    /** Número de cambios por entidad, p. ej. {cliente=3, pedido=2}. */
    public static Map<String, Integer> contarPorEntidad(List<JSONObject> cambios) {
        Map<String, Integer> cuenta = new LinkedHashMap<>();
        for (JSONObject c : cambios) {
            String entidad = c.optString("entidad");
            Integer actual = cuenta.get(entidad);
            cuenta.put(entidad, actual == null ? 1 : actual + 1);
        }
        return cuenta;
    }

    public static synchronized void vaciar(Context contexto) {
        preferencias(contexto).edit().remove(CLAVE).apply();
    }

    // ---------- Exportación ----------

    /** Crea el JSON: cabecera con fecha y usuario, y la lista completa de cambios. */
    public static File exportarJson(Context contexto, List<JSONObject> cambios, File destino)
            throws IOException {
        try {
            JSONObject raiz = new JSONObject();
            raiz.put("aplicacion", "DecaSport");
            raiz.put("generado", ahora("yyyy-MM-dd'T'HH:mm:ssXXX"));
            raiz.put("usuario", usuario(contexto));
            raiz.put("total", cambios.size());
            JSONArray lista = new JSONArray();
            for (JSONObject c : cambios) lista.put(c);
            raiz.put("cambios", lista);
            escribir(destino, raiz.toString(2));
            return destino;
        } catch (JSONException e) {
            throw new IOException("No se pudo generar el JSON", e);
        }
    }

    /** Crea el CSV: una fila por cambio, con los datos resumidos en la última columna. */
    public static File exportarCsv(List<JSONObject> cambios, File destino) throws IOException {
        StringBuilder csv = new StringBuilder();
        csv.append('﻿'); // BOM: así Excel muestra bien las tildes
        fila(csv, "fecha", "usuario", "entidad", "accion", "id", "detalle");
        for (JSONObject c : cambios) {
            fila(csv, c.optString("fecha"), c.optString("usuario"), c.optString("entidad"),
                    c.optString("accion"), c.optString("id"), detalle(c));
        }
        escribir(destino, csv.toString());
        return destino;
    }

    /**
     * Texto legible de los datos de un cambio.
     * Alta/baja: "nombre=Iker | email=..."; modificación: "email: viejo → nuevo".
     */
    public static String detalle(JSONObject cambio) {
        JSONObject datos = cambio.optJSONObject("datos");
        if (datos == null) return "";
        JSONObject antes = datos.optJSONObject("antes");
        JSONObject despues = datos.optJSONObject("despues");
        StringBuilder texto = new StringBuilder();
        if (antes != null && despues != null) {
            for (Iterator<String> it = despues.keys(); it.hasNext(); ) {
                String campo = it.next();
                String viejo = antes.optString(campo);
                String nuevo = despues.optString(campo);
                if (!viejo.equals(nuevo)) {
                    if (texto.length() > 0) texto.append(" | ");
                    texto.append(campo).append(": ").append(viejo).append(" → ").append(nuevo);
                }
            }
        } else {
            for (Iterator<String> it = datos.keys(); it.hasNext(); ) {
                String campo = it.next();
                if (texto.length() > 0) texto.append(" | ");
                texto.append(campo).append('=').append(valor(datos.opt(campo)));
            }
        }
        return texto.toString();
    }

    // Las listas (p. ej. las líneas de un pedido) se escriben como [a, b, c];
    // un objeto de la lista se resume con sus valores separados por espacios.
    private static String valor(Object v) {
        if (v instanceof JSONArray) {
            JSONArray lista = (JSONArray) v;
            StringBuilder s = new StringBuilder("[");
            for (int i = 0; i < lista.length(); i++) {
                if (i > 0) s.append(", ");
                s.append(valor(lista.opt(i)));
            }
            return s.append(']').toString();
        }
        if (v instanceof JSONObject) {
            JSONObject o = (JSONObject) v;
            StringBuilder s = new StringBuilder();
            for (Iterator<String> it = o.keys(); it.hasNext(); ) {
                if (s.length() > 0) s.append(' ');
                s.append(o.optString(it.next()));
            }
            return s.toString();
        }
        return v == null || v == JSONObject.NULL ? "" : String.valueOf(v);
    }

    // ---------- Auxiliares ----------

    private static synchronized void guardar(Context contexto, JSONObject cambio) {
        JSONArray array = leer(contexto);
        array.put(cambio);
        preferencias(contexto).edit().putString(CLAVE, array.toString()).apply();
    }

    private static JSONArray leer(Context contexto) {
        String json = preferencias(contexto).getString(CLAVE, null);
        if (json == null) return new JSONArray();
        try {
            return new JSONArray(json);
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    private static SharedPreferences preferencias(Context contexto) {
        return contexto.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    // El usuario es el nombre que guarda la pantalla de inicio de sesión.
    private static String usuario(Context contexto) {
        return contexto.getApplicationContext()
                .getSharedPreferences(MenuLateral.PREFS, Context.MODE_PRIVATE)
                .getString(MenuLateral.CLAVE_NOMBRE, "");
    }

    static String ahora(String patron) {
        return new SimpleDateFormat(patron, Locale.ROOT).format(new Date());
    }

    // Une los valores con ';' y entrecomilla los que lo necesitan (RFC 4180).
    private static void fila(StringBuilder csv, String... valores) {
        for (int i = 0; i < valores.length; i++) {
            if (i > 0) csv.append(SEPARADOR_CSV);
            String v = valores[i] == null ? "" : valores[i];
            if (v.indexOf(SEPARADOR_CSV) >= 0 || v.indexOf('"') >= 0
                    || v.indexOf('\n') >= 0 || v.indexOf('\r') >= 0) {
                csv.append('"').append(v.replace("\"", "\"\"")).append('"');
            } else {
                csv.append(v);
            }
        }
        csv.append("\r\n");
    }

    private static void escribir(File destino, String contenido) throws IOException {
        File carpeta = destino.getParentFile();
        if (carpeta != null && !carpeta.exists() && !carpeta.mkdirs()) {
            throw new IOException("No se pudo crear " + carpeta);
        }
        try (Writer w = new OutputStreamWriter(new FileOutputStream(destino), StandardCharsets.UTF_8)) {
            w.write(contenido);
        }
    }
}
