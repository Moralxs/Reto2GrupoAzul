package modelo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

/** Colección clientes de la API (_id). usuario_id = comercial al que se asocia. */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonNaming(SnakeCaseStrategy.class)
public record Cliente(@JsonProperty("_id") long id, String razonSocial, String nif, String email,
        String telefono, String direccion, Long usuarioId) {
}
