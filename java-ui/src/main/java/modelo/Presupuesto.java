package modelo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Presupuesto (oferta) para un cliente, normalmente ligado a una oportunidad.
 * Flujo: BORRADOR -> ENVIADO -> ACEPTADO -> PEDIDO (o RECHAZADO / CADUCADO).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonNaming(SnakeCaseStrategy.class)
public record Presupuesto(long id, Long oportunidadId, long clienteId, long usuarioId, String fecha,
        String validoHasta, String estado, List<LineaPresupuesto> lineas, String delegacion,
        String observaciones, Long ventaId) {
    public static final BigDecimal IVA = new BigDecimal("0.21");
    public static final List<String> ESTADOS =
            List.of("BORRADOR", "ENVIADO", "ACEPTADO", "RECHAZADO", "CADUCADO", "PEDIDO");

    public BigDecimal baseImponible() {
        return lineas.stream().map(LineaPresupuesto::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal total() {
        return baseImponible().multiply(BigDecimal.ONE.add(IVA)).setScale(2, RoundingMode.HALF_UP);
    }

    public String numero() {
        return "P-" + id;
    }

    public Presupuesto conEstado(String nuevo, Long venta) {
        return new Presupuesto(id, oportunidadId, clienteId, usuarioId, fecha, validoHasta, nuevo,
                lineas, delegacion, observaciones, venta);
    }
}
