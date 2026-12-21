package modelo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

/**
 * Acción de seguimiento comercial (llamada, email, visita...) sobre una oportunidad
 * y, si procede, sobre un presupuesto. proxima_accion/fecha_proxima = recordatorio.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonNaming(SnakeCaseStrategy.class)
public record Seguimiento(long id, Long oportunidadId, Long presupuestoId, String fecha, String tipo,
        String descripcion, String proximaAccion, String fechaProxima, boolean hecha, String usuario) {
    public static final java.util.List<String> TIPOS =
            java.util.List.of("LLAMADA", "EMAIL", "VISITA", "REUNION", "NOTA", "SISTEMA");

    public Seguimiento marcarHecha() {
        return new Seguimiento(id, oportunidadId, presupuestoId, fecha, tipo, descripcion,
                proximaAccion, fechaProxima, true, usuario);
    }
}
