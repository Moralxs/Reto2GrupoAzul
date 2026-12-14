package api;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Cliente HTTP de la API de DecaSport (carpeta API del repositorio).
 * La URL base se puede cambiar con -Ddecasport.api=http://host:puerto/api
 */
public final class ApiCliente {

	private static final String BASE = System.getProperty("decasport.api",
			System.getenv().getOrDefault("DECASPORT_API", "http://127.0.0.1:5086/api"));
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
	private static final Gson GSON = new Gson();

	private ApiCliente() {
	}

	// ---------- Acceso ----------

	public static JsonObject registrar(String username, String password, String razonSocial, String nif) {
		JsonObject cuerpo = new JsonObject();
		cuerpo.addProperty("username", username);
		cuerpo.addProperty("password", password);
		cuerpo.addProperty("razon_social", razonSocial);
		cuerpo.addProperty("nif", nif);
		return post("/registro", cuerpo).getAsJsonObject();
	}

	public static JsonObject login(String username, String password) {
		JsonObject cuerpo = new JsonObject();
		cuerpo.addProperty("username", username);
		cuerpo.addProperty("password", password);
		return post("/login", cuerpo).getAsJsonObject();
	}

	// ---------- Consultas ----------

	public static JsonArray roles() {
		return get("/roles").getAsJsonArray();
	}

	public static JsonArray usuarios() {
		return get("/usuarios").getAsJsonArray();
	}

	public static JsonArray clientes() {
		return get("/clientes").getAsJsonArray();
	}

	public static JsonArray partners() {
		return get("/partners").getAsJsonArray();
	}

	public static JsonArray productos() {
		return get("/productos").getAsJsonArray();
	}

	public static JsonArray ventas() {
		return get("/ventas").getAsJsonArray();
	}

	public static JsonArray reuniones() {
		return get("/reuniones").getAsJsonArray();
	}

	// ---------- Altas y bajas ----------

	public static JsonObject crearUsuario(JsonObject usuario) {
		return post("/usuarios", usuario).getAsJsonObject();
	}

	public static void borrarUsuario(int id) {
		enviar(HttpRequest.newBuilder(uri("/usuarios/" + id)).DELETE().build());
	}

	public static JsonObject crearVenta(JsonObject venta) {
		return post("/ventas", venta).getAsJsonObject();
	}

	public static JsonObject crearReunion(JsonObject reunion) {
		return post("/reuniones", reunion).getAsJsonObject();
	}

	public static JsonObject enviarDelegacion(JsonObject datos) {
		return post("/delegacion", datos).getAsJsonObject();
	}

	// ---------- HTTP ----------

	private static JsonElement get(String ruta) {
		return enviar(HttpRequest.newBuilder(uri(ruta)).GET().build());
	}

	private static JsonElement post(String ruta, JsonObject cuerpo) {
		HttpRequest peticion = HttpRequest.newBuilder(uri(ruta))
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(cuerpo)))
				.build();
		return enviar(peticion);
	}

	private static URI uri(String ruta) {
		return URI.create(BASE + ruta);
	}

	private static JsonElement enviar(HttpRequest peticion) {
		HttpResponse<String> respuesta;
		try {
			respuesta = HTTP.send(peticion, HttpResponse.BodyHandlers.ofString());
		} catch (IOException e) {
			throw new ApiException("No se puede conectar con la API (" + BASE + "). ¿Está arrancada?");
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new ApiException("Petición interrumpida");
		}
		String texto = respuesta.body();
		JsonElement json = null;
		if (texto != null && !texto.isBlank()) {
			try {
				json = JsonParser.parseString(texto);
			} catch (RuntimeException e) {
				json = null;
			}
		}
		if (respuesta.statusCode() >= 400) {
			String mensaje = (json != null && json.isJsonObject() && json.getAsJsonObject().has("error"))
					? json.getAsJsonObject().get("error").getAsString()
					: "Error " + respuesta.statusCode();
			throw new ApiException(mensaje);
		}
		return json != null ? json : new JsonObject();
	}
}
