package modelo;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * Estado compartido mientras la aplicación está abierta: usuario conectado,
 * carrito del cliente y registro de cambios para "Enviar a delegación".
 */
public final class Sesion {

	public static final String ROL_ADMIN = "ADMIN";

	private static JsonObject usuario;
	private static final Map<Integer, LineaCarrito> CARRITO = new LinkedHashMap<>();
	private static final JsonArray CAMBIOS = new JsonArray();
	private static final Gson GSON = new Gson();

	private Sesion() {
	}

	// ---------- Usuario ----------

	public static void iniciar(JsonObject u) {
		usuario = u;
		CARRITO.clear();
	}

	public static void cerrar() {
		usuario = null;
		CARRITO.clear();
	}

	public static JsonObject getUsuario() {
		return usuario;
	}

	public static int getUsuarioId() {
		return usuario.get("_id").getAsInt();
	}

	public static String getUsername() {
		return usuario == null ? "" : usuario.get("username").getAsString();
	}

	public static String getRol() {
		return usuario == null || usuario.get("rol").isJsonNull() ? "" : usuario.get("rol").getAsString();
	}

	public static boolean esAdmin() {
		return ROL_ADMIN.equals(getRol());
	}

	/** cliente_id del usuario, o null si no es un cliente. */
	public static Integer getClienteId() {
		if (usuario == null || !usuario.has("cliente_id") || usuario.get("cliente_id").isJsonNull()) return null;
		return usuario.get("cliente_id").getAsInt();
	}

	// ---------- Carrito ----------

	public static void anadirAlCarrito(int productoId, String sku, String nombre, double precio) {
		CARRITO.computeIfAbsent(productoId, id -> new LineaCarrito(id, sku, nombre, precio)).sumar(1);
	}

	public static void quitarDelCarrito(int productoId) {
		CARRITO.remove(productoId);
	}

	public static void vaciarCarrito() {
		CARRITO.clear();
	}

	public static List<LineaCarrito> getCarrito() {
		return Collections.unmodifiableList(new ArrayList<>(CARRITO.values()));
	}

	// ---------- Registro de cambios ----------

	/** Apunta un cambio hecho en una pantalla para exportarlo después en JSON. */
	public static void registrar(String pantalla, String coleccion, String operacion, Object documento) {
		JsonObject cambio = new JsonObject();
		cambio.addProperty("pantalla", pantalla);
		cambio.addProperty("coleccion", coleccion);
		cambio.addProperty("operacion", operacion);
		cambio.addProperty("hora", LocalDateTime.now().withNano(0).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
		JsonElement doc = documento instanceof JsonElement e ? e : GSON.toJsonTree(documento);
		cambio.add("documento", doc);
		CAMBIOS.add(cambio);
	}

	public static JsonArray getCambios() {
		return CAMBIOS.deepCopy();
	}

	public static void limpiarCambios() {
		while (!CAMBIOS.isEmpty()) CAMBIOS.remove(0);
	}
}
