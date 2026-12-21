package modelo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.math.BigDecimal;
import java.util.List;

/** Pedido de venta. Los importes llegan en euros con 2 decimales. */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonNaming(SnakeCaseStrategy.class)
public record Venta(@JsonProperty("_id") long id, long clienteId, long usuarioId, String fecha, String estado,
        BigDecimal baseImponible, BigDecimal total, List<LineaVenta> lineas,
        String fechaPago, String fechaEnvio, String delegacion) {
    public static final List<String> ESTADOS = List.of("BORRADOR", "CONFIRMADA", "ENTREGADA", "ANULADA");

    public boolean cerrada() {
        return "ENTREGADA".equals(estado) || "ANULADA".equals(estado);
    }
}
