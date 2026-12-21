package modelo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

/** Visita de la agenda: fecha AAAA-MM-DD y hora HH:MM. Se guarda en local (la API no tiene agenda). */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonNaming(SnakeCaseStrategy.class)
public record Cita(long id, String fecha, String hora, long partnerId, String partner, long usuarioId, String notas) {
}
