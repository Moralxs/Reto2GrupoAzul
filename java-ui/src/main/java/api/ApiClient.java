package api;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.List;
import util.Config;

/** Llamadas a la API REST. Bloquean: desde Swing hay que usarlas dentro de un SwingWorker. */
public class ApiClient {
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final ObjectMapper json = new ObjectMapper();
    private final String base = Config.get("api.url", "http://localhost:3000");
    private final String token = Config.get("api.token", "");

    public <T> List<T> listar(String ruta, Class<T> tipo) throws IOException, InterruptedException {
        String cuerpo = enviar(peticion(ruta).GET());
        return json.readValue(cuerpo, json.getTypeFactory().constructCollectionType(List.class, tipo));
    }

    public String crear(String ruta, Object datos) throws IOException, InterruptedException {
        return enviar(peticion(ruta)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(datos))));
    }

    private HttpRequest.Builder peticion(String ruta) {
        var b = HttpRequest.newBuilder(URI.create(base + ruta)).timeout(Duration.ofSeconds(10));
        if (!token.isBlank()) b.header("Authorization", "Bearer " + token);
        return b;
    }

    private String enviar(HttpRequest.Builder b) throws IOException, InterruptedException {
        var r = http.send(b.build(), HttpResponse.BodyHandlers.ofString());
        if (r.statusCode() < 300) return r.body();
        throw new IOException(switch (r.statusCode()) {
            case 401, 403 -> "No tienes permiso. Revisa el token.";
            case 404 -> "No se ha encontrado el registro.";
            case 409 -> "La operación choca con el estado actual de los datos.";
            default -> "Error del servidor: " + r.statusCode();
        });
    }
}
