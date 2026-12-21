package modelo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.math.BigDecimal;
import java.util.List;

/**
 * Oportunidad comercial (colección oportunidades del modelo). Se guarda en local:
 * la API solo recibe el pedido final. venta_id se rellena al convertir en pedido.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonNaming(SnakeCaseStrategy.class)
public record Oportunidad(long id, long clienteId, long usuarioId, String titulo, String etapa,
        BigDecimal importeEstimado, int probabilidad, String fechaCreacion, String fechaCierrePrevista,
        Long ventaId, String notas) {
    public static final List<String> ETAPAS =
            List.of("NUEVA", "CUALIFICADA", "PROPUESTA", "NEGOCIACION", "GANADA", "PERDIDA");

    public boolean abierta() {
        return !"GANADA".equals(etapa) && !"PERDIDA".equals(etapa);
    }

    public Oportunidad conEtapa(String nueva) {
        int p = switch (nueva) { case "GANADA" -> 100; case "PERDIDA" -> 0; default -> probabilidad; };
        return new Oportunidad(id, clienteId, usuarioId, titulo, nueva, importeEstimado, p,
                fechaCreacion, fechaCierrePrevista, ventaId, notas);
    }

    public Oportunidad conVenta(long venta) {
        return new Oportunidad(id, clienteId, usuarioId, titulo, "GANADA", importeEstimado, 100,
                fechaCreacion, fechaCierrePrevista, venta, notas);
    }
}
