package modelo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonNaming(SnakeCaseStrategy.class)
public record Oportunidad(long id, long clienteId, long usuarioId, String titulo, String etapa, long importeEstimado, int probabilidad, String fechaCreacion, String fechaCierrePrevista, Long ventaId) {
}
