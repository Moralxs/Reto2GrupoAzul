package modelo;

import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonNaming(SnakeCaseStrategy.class)
public record Producto(@JsonProperty("_id") long id, String sku, String nombre,
        BigDecimal precioVenta, BigDecimal precioCoste, int stockActual, int stockMinimo,
        Long proveedorId, String tipo, String imagen) {
}
