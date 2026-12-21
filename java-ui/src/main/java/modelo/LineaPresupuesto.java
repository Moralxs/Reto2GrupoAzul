package modelo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Línea de presupuesto. Se guarda el precio del catálogo en el momento de presupuestar.
 * No hay descuento por línea: la API calcula el pedido con precio_venta, y así presupuesto y pedido cuadran.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonNaming(SnakeCaseStrategy.class)
public record LineaPresupuesto(long productoId, String sku, String nombre, int cantidad,
        BigDecimal precioUnitario) {
    public BigDecimal subtotal() {
        return precioUnitario.multiply(BigDecimal.valueOf(cantidad)).setScale(2, RoundingMode.HALF_UP);
    }
}
