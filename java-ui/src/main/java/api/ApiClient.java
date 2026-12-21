package api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import modelo.Cliente;
import modelo.Inventario;
import modelo.Partner;
import modelo.Producto;
import modelo.Venta;
import util.Config;

/**
 * Llamadas a la API REST. Bloquean: desde Swing hay que usarlas dentro de un SwingWorker.
 * Las rutas van sin el prefijo /api: ese prefijo va en la propiedad api.url del config.
 */
public class ApiClient {
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final ObjectMapper json = new ObjectMapper();
    /** Las rutas de la API cuelgan de /api (ver API/server.js). */
    public static final String URL_POR_DEFECTO = "http://localhost:3000/api";

    private final String base = quitarBarra(Config.get("api.url", URL_POR_DEFECTO));
    private final String token = Config.get("api.token", "");

    // ---------- Salud ----------

    /** GET /health */
    public boolean salud() {
        try {
            enviar(peticion("/health").GET());
            return true;
        } catch (IOException | IllegalArgumentException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    // ---------- Clientes ----------

    public List<Cliente> listarClientes() throws IOException, InterruptedException {
        return listar("/clientes", Cliente.class);
    }

    public Cliente obtenerCliente(long id) throws IOException, InterruptedException {
        return obtener("/clientes/" + id, Cliente.class);
    }

    /** Error 409 si el NIF ya existe. */
    public Cliente crearCliente(Cliente c) throws IOException, InterruptedException {
        return crear("/clientes", c, Cliente.class);
    }

    public Cliente actualizarCliente(long id, Cliente c) throws IOException, InterruptedException {
        return actualizar("/clientes/" + id, c, Cliente.class);
    }

    /** Error 409 si el cliente tiene ventas activas. */
    public void eliminarCliente(long id) throws IOException, InterruptedException {
        eliminar("/clientes/" + id);
    }

    // ---------- Productos ----------

    public List<Producto> listarProductos() throws IOException, InterruptedException {
        return listarProductos(null);
    }

    /** GET /productos?tipo=... (tipo null o vacío = todos). */
    public List<Producto> listarProductos(String tipo) throws IOException, InterruptedException {
        String filtro = tipo == null || tipo.isBlank() ? "" : "?tipo=" + codificar(tipo);
        return listar("/productos" + filtro, Producto.class);
    }

    public Producto obtenerProducto(long id) throws IOException, InterruptedException {
        return obtener("/productos/" + id, Producto.class);
    }

    public Producto obtenerProductoPorSku(String sku) throws IOException, InterruptedException {
        return obtener("/productos/sku/" + codificar(sku), Producto.class);
    }

    /** Error 409 si el SKU ya existe. */
    public Producto crearProducto(Producto p) throws IOException, InterruptedException {
        return crear("/productos", p, Producto.class);
    }

    public Producto actualizarProducto(long id, Producto p) throws IOException, InterruptedException {
        return actualizar("/productos/" + id, p, Producto.class);
    }

    /** Error 409 si el producto está en una venta activa. */
    public void eliminarProducto(long id) throws IOException, InterruptedException {
        eliminar("/productos/" + id);
    }

    // ---------- Ventas ----------

    public List<Venta> listarVentas() throws IOException, InterruptedException {
        return listar("/ventas", Venta.class);
    }

    public Venta obtenerVenta(long id) throws IOException, InterruptedException {
        return obtener("/ventas/" + id, Venta.class);
    }

    /**
     * Error 404 si el cliente o un producto no existen, 409 si no hay stock.
     * {@code datos} es lo que espera la API (cliente, líneas...): un Map o un objeto propio.
     */
    public Venta crearVenta(Object datos) throws IOException, InterruptedException {
        return crear("/ventas", datos, Venta.class);
    }

    /** Línea que se manda al crear un pedido: la API pone el precio y calcula subtotales e IVA. */
    public record LineaPedido(long producto_id, int cantidad) {}

    /** POST /ventas con lo que espera la API: cliente_id, usuario_id, lineas y delegacion. */
    public Venta crearPedido(long clienteId, long usuarioId, List<LineaPedido> lineas, String delegacion)
            throws IOException, InterruptedException {
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("cliente_id", clienteId);
        datos.put("usuario_id", usuarioId);
        datos.put("lineas", lineas);
        if (delegacion != null && !delegacion.isBlank()) datos.put("delegacion", delegacion);
        return crearVenta(datos);
    }

    /** PUT /ventas/:id: solo fecha_pago, fecha_envio y delegacion (los nulos no se tocan). */
    public Venta actualizarFechasVenta(long id, String fechaPago, String fechaEnvio, String delegacion)
            throws IOException, InterruptedException {
        Map<String, Object> datos = new LinkedHashMap<>();
        if (fechaPago != null) datos.put("fecha_pago", fechaPago);
        if (fechaEnvio != null) datos.put("fecha_envio", fechaEnvio);
        if (delegacion != null) datos.put("delegacion", delegacion);
        return actualizarVenta(id, datos);
    }

    public Venta actualizarVenta(long id, Object datos) throws IOException, InterruptedException {
        return actualizar("/ventas/" + id, datos, Venta.class);
    }

    /** PUT /ventas/:id/estado. Error 409 si ya está en ese estado o la venta está cerrada. */
    public Venta cambiarEstadoVenta(long id, String estado) throws IOException, InterruptedException {
        return actualizar("/ventas/" + id + "/estado", Map.of("estado", estado), Venta.class);
    }

    /** Error 409 si la venta está activa. */
    public void eliminarVenta(long id) throws IOException, InterruptedException {
        eliminar("/ventas/" + id);
    }

    // ---------- Inventario (solo lectura) ----------

    public List<Inventario> listarInventario() throws IOException, InterruptedException {
        return listarInventario(null);
    }

    /** GET /inventario?producto_id=... (null = todos los movimientos). */
    public List<Inventario> listarInventario(Long productoId) throws IOException, InterruptedException {
        String filtro = productoId == null ? "" : "?producto_id=" + productoId;
        return listar("/inventario" + filtro, Inventario.class);
    }

    public Inventario obtenerInventario(long id) throws IOException, InterruptedException {
        return obtener("/inventario/" + id, Inventario.class);
    }

    // ---------- Partners ----------

    public List<Partner> listarPartners() throws IOException, InterruptedException {
        return listar("/partners", Partner.class);
    }

    public Partner obtenerPartner(long id) throws IOException, InterruptedException {
        return obtener("/partners/" + id, Partner.class);
    }

    /** Error 409 si el CIF ya existe. */
    public Partner crearPartner(Partner p) throws IOException, InterruptedException {
        return crear("/partners", p, Partner.class);
    }

    public Partner actualizarPartner(long id, Partner p) throws IOException, InterruptedException {
        return actualizar("/partners/" + id, p, Partner.class);
    }

    public void eliminarPartner(long id) throws IOException, InterruptedException {
        eliminar("/partners/" + id);
    }

    // ---------- Verbos genéricos ----------

    public <T> List<T> listar(String ruta, Class<T> tipo) throws IOException, InterruptedException {
        String cuerpo = enviar(peticion(ruta).GET());
        return json.readValue(cuerpo, json.getTypeFactory().constructCollectionType(List.class, tipo));
    }

    public <T> T obtener(String ruta, Class<T> tipo) throws IOException, InterruptedException {
        return json.readValue(enviar(peticion(ruta).GET()), tipo);
    }

    public String crear(String ruta, Object datos) throws IOException, InterruptedException {
        return enviar(peticion(ruta)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(cuerpoJson(datos))));
    }

    public <T> T crear(String ruta, Object datos, Class<T> tipo) throws IOException, InterruptedException {
        return json.readValue(crear(ruta, datos), tipo);
    }

    public <T> T actualizar(String ruta, Object datos, Class<T> tipo) throws IOException, InterruptedException {
        String cuerpo = enviar(peticion(ruta)
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(cuerpoJson(datos))));
        return json.readValue(cuerpo, tipo);
    }

    public void eliminar(String ruta) throws IOException, InterruptedException {
        enviar(peticion(ruta).DELETE());
    }

    // ---------- Internos ----------

    /** El id va en la URL, no en el cuerpo: se quita para no mandar id=0 al crear. */
    private String cuerpoJson(Object datos) throws IOException {
        if (datos instanceof Map<?, ?>) return json.writeValueAsString(datos);
        Map<String, Object> campos = json.convertValue(datos, new com.fasterxml.jackson.core.type.TypeReference<LinkedHashMap<String, Object>>() {});
        campos.remove("id");
        campos.remove("_id");
        return json.writeValueAsString(campos);
    }

    private static String quitarBarra(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    private static String codificar(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private HttpRequest.Builder peticion(String ruta) {
        var b = HttpRequest.newBuilder(URI.create(base + ruta)).timeout(Duration.ofSeconds(10));
        if (!token.isBlank()) b.header("Authorization", "Bearer " + token);
        return b;
    }

    private String enviar(HttpRequest.Builder b) throws IOException, InterruptedException {
        var r = http.send(b.build(), HttpResponse.BodyHandlers.ofString());
        if (r.statusCode() < 300) return r.body();
        String detalle = mensajeDelServidor(r.body());
        throw new IOException(switch (r.statusCode()) {
            case 400 -> "Datos no válidos." + detalle;
            case 401, 403 -> "No tienes permiso. Revisa el token en Configuración.";
            case 503 -> "La API no tiene token configurado." + detalle;
            case 404 -> "No se ha encontrado el registro." + detalle;
            case 409 -> "La operación choca con el estado actual de los datos." + detalle;
            default -> "Error del servidor: " + r.statusCode();
        });
    }

    /** Si la API devuelve {"error": "..."} o {"mensaje": "..."}, lo añade al aviso. */
    private String mensajeDelServidor(String cuerpo) {
        try {
            JsonNode n = json.readTree(cuerpo);
            for (String campo : new String[]{"error", "mensaje", "message"})
                if (n.hasNonNull(campo) && n.get(campo).isTextual()) return " " + n.get(campo).asText();
        } catch (IOException | RuntimeException e) {
            // cuerpo vacío o no JSON: se ignora
        }
        return "";
    }
}
