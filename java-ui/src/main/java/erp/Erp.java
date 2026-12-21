package erp;

import api.ApiClient;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import modelo.*;
import util.Almacen;
import util.Sesion;

/**
 * Reglas del ciclo comercial: Oportunidad -> Presupuesto -> Seguimiento -> Pedido.
 * Oportunidades, presupuestos y seguimiento se guardan en local (util.Almacen);
 * solo el pedido se envía a la API (POST /ventas), que es quien descuenta stock.
 * Todo bloquea: desde Swing se llama dentro de un SwingWorker.
 */
public final class Erp {
    public static final Almacen<Oportunidad> OPORTUNIDADES = new Almacen<>("oportunidades", Oportunidad.class, Oportunidad::id);
    public static final Almacen<Presupuesto> PRESUPUESTOS = new Almacen<>("presupuestos", Presupuesto.class, Presupuesto::id);
    public static final Almacen<Seguimiento> SEGUIMIENTO = new Almacen<>("seguimiento", Seguimiento.class, Seguimiento::id);

    /** Días de validez por defecto de un presupuesto. */
    public static final int VALIDEZ_DIAS = 30;

    private static final DateTimeFormatter MINUTOS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private Erp() {}

    public static String ahora() {
        return LocalDateTime.now().format(MINUTOS);
    }

    public static String hoy() {
        return LocalDate.now().toString();
    }

    // ---------- Oportunidades ----------

    public static Oportunidad guardarOportunidad(Oportunidad o) throws IOException {
        if (o.titulo() == null || o.titulo().isBlank()) throw new IllegalArgumentException("El título es obligatorio.");
        if (o.probabilidad() < 0 || o.probabilidad() > 100)
            throw new IllegalArgumentException("La probabilidad va de 0 a 100.");
        boolean nueva = o.id() == 0;
        Oportunidad g = nueva ? new Oportunidad(OPORTUNIDADES.nuevoId(), o.clienteId(), o.usuarioId(), o.titulo(),
                o.etapa(), o.importeEstimado(), o.probabilidad(), hoy(), o.fechaCierrePrevista(), null, o.notas()) : o;
        OPORTUNIDADES.guardar(g);
        if (nueva) sistema(g.id(), null, "Oportunidad creada: " + g.titulo());
        Sesion.anotar((nueva ? "Alta" : "Edición") + " de la oportunidad " + g.id());
        return g;
    }

    public static void cambiarEtapa(Oportunidad o, String etapa) throws IOException {
        if (!o.abierta()) throw new IllegalStateException("La oportunidad está " + o.etapa() + " y ya no se puede cambiar.");
        if ("GANADA".equals(etapa))
            throw new IllegalStateException("Una oportunidad se gana al convertir un presupuesto aceptado en pedido.");
        OPORTUNIDADES.guardar(o.conEtapa(etapa));
        sistema(o.id(), null, "Etapa: " + o.etapa() + " → " + etapa);
        Sesion.anotar("Oportunidad " + o.id() + " pasa a " + etapa);
    }

    public static void eliminarOportunidad(Oportunidad o) throws IOException {
        boolean conPresupuestos = PRESUPUESTOS.todos().stream().anyMatch(p -> Long.valueOf(o.id()).equals(p.oportunidadId()));
        if (conPresupuestos) throw new IllegalStateException("La oportunidad tiene presupuestos: márcala como PERDIDA en vez de borrarla.");
        OPORTUNIDADES.eliminar(o.id());
        Sesion.anotar("Baja de la oportunidad " + o.id());
    }

    // ---------- Presupuestos ----------

    /** Presupuesto vacío a partir de una oportunidad (o suelto si oportunidad es null). */
    public static Presupuesto nuevoPresupuesto(Oportunidad o, long clienteId, String delegacion) {
        return new Presupuesto(0, o == null ? null : o.id(), o == null ? clienteId : o.clienteId(),
                o == null ? Sesion.usuarioId() : o.usuarioId(), hoy(), LocalDate.now().plusDays(VALIDEZ_DIAS).toString(),
                "BORRADOR", List.of(), delegacion, "", null);
    }

    public static Presupuesto guardarPresupuesto(Presupuesto p) throws IOException {
        if (!"BORRADOR".equals(p.estado())) throw new IllegalStateException("Solo se puede modificar un presupuesto en BORRADOR.");
        if (p.lineas().isEmpty()) throw new IllegalArgumentException("Añade al menos un producto.");
        boolean nuevo = p.id() == 0;
        Presupuesto g = nuevo ? new Presupuesto(PRESUPUESTOS.nuevoId(), p.oportunidadId(), p.clienteId(), p.usuarioId(),
                p.fecha(), p.validoHasta(), p.estado(), p.lineas(), p.delegacion(), p.observaciones(), null) : p;
        PRESUPUESTOS.guardar(g);
        if (g.oportunidadId() != null) {
            // Al presupuestar, la oportunidad pasa a PROPUESTA y su importe estimado es el del presupuesto
            var o = OPORTUNIDADES.buscar(g.oportunidadId());
            if (o.isPresent() && o.get().abierta()) {
                Oportunidad op = o.get();
                String etapa = List.of("NUEVA", "CUALIFICADA").contains(op.etapa()) ? "PROPUESTA" : op.etapa();
                OPORTUNIDADES.guardar(new Oportunidad(op.id(), op.clienteId(), op.usuarioId(), op.titulo(), etapa,
                        g.baseImponible(), Math.max(op.probabilidad(), 50), op.fechaCreacion(), op.fechaCierrePrevista(),
                        op.ventaId(), op.notas()));
            }
        }
        if (nuevo) sistema(g.oportunidadId(), g.id(), "Presupuesto " + g.numero() + " creado");
        Sesion.anotar((nuevo ? "Alta" : "Edición") + " del presupuesto " + g.numero());
        return g;
    }

    /** Transiciones permitidas del presupuesto (el paso a PEDIDO solo lo hace convertirEnPedido). */
    public static List<String> siguientesEstados(Presupuesto p) {
        if (caducado(p) && List.of("BORRADOR", "ENVIADO").contains(p.estado())) return List.of("CADUCADO");
        return switch (p.estado()) {
            case "BORRADOR" -> List.of("ENVIADO");
            case "ENVIADO" -> List.of("ACEPTADO", "RECHAZADO", "BORRADOR");
            case "RECHAZADO", "CADUCADO" -> List.of("BORRADOR");
            default -> List.of();
        };
    }

    public static boolean caducado(Presupuesto p) {
        return p.validoHasta() != null && LocalDate.parse(p.validoHasta()).isBefore(LocalDate.now());
    }

    public static void cambiarEstado(Presupuesto p, String estado) throws IOException {
        if (!siguientesEstados(p).contains(estado))
            throw new IllegalStateException("Un presupuesto " + p.estado() + " no puede pasar a " + estado + ".");
        PRESUPUESTOS.guardar(p.conEstado(estado, null));
        if (p.oportunidadId() != null && "ACEPTADO".equals(estado)) moverOportunidad(p.oportunidadId(), "NEGOCIACION");
        sistema(p.oportunidadId(), p.id(), "Presupuesto " + p.numero() + ": " + p.estado() + " → " + estado);
        Sesion.anotar("Presupuesto " + p.numero() + " pasa a " + estado);
    }

    /**
     * Presupuesto ACEPTADO -> POST /ventas. Si la API responde bien, el presupuesto queda en PEDIDO,
     * la oportunidad GANADA con su venta_id, y se apunta en el seguimiento.
     * Si la API falla (sin stock, sin token...) no se cambia nada en local.
     */
    public static Venta convertirEnPedido(Presupuesto p) throws IOException, InterruptedException {
        if (!"ACEPTADO".equals(p.estado()))
            throw new IllegalStateException("Solo un presupuesto ACEPTADO se convierte en pedido.");
        if (p.ventaId() != null) throw new IllegalStateException("Este presupuesto ya generó el pedido " + p.ventaId() + ".");
        var lineas = p.lineas().stream().map(l -> new ApiClient.LineaPedido(l.productoId(), l.cantidad())).toList();
        Venta v = new ApiClient().crearPedido(p.clienteId(), p.usuarioId(), lineas, p.delegacion());
        PRESUPUESTOS.guardar(p.conEstado("PEDIDO", v.id()));
        if (p.oportunidadId() != null) {
            var o = OPORTUNIDADES.buscar(p.oportunidadId());
            if (o.isPresent()) OPORTUNIDADES.guardar(o.get().conVenta(v.id()));
        }
        sistema(p.oportunidadId(), p.id(), "Presupuesto " + p.numero() + " convertido en pedido nº " + v.id()
                + " (" + util.Dinero.formatear(v.total()) + ")");
        Sesion.anotar("Pedido " + v.id() + " creado desde el presupuesto " + p.numero());
        return v;
    }

    private static void moverOportunidad(long id, String etapa) throws IOException {
        var o = OPORTUNIDADES.buscar(id);
        if (o.isPresent() && o.get().abierta() && !etapa.equals(o.get().etapa())) {
            OPORTUNIDADES.guardar(o.get().conEtapa(etapa));
        }
    }

    // ---------- Seguimiento ----------

    public static Seguimiento guardarSeguimiento(Seguimiento s) throws IOException {
        if (s.descripcion() == null || s.descripcion().isBlank()) throw new IllegalArgumentException("Describe la acción.");
        if (s.fechaProxima() != null && !s.fechaProxima().isBlank() && LocalDate.parse(s.fechaProxima()).isBefore(LocalDate.now()))
            throw new IllegalArgumentException("La próxima acción no puede ser en el pasado.");
        Seguimiento g = s.id() == 0 ? new Seguimiento(SEGUIMIENTO.nuevoId(), s.oportunidadId(), s.presupuestoId(),
                s.fecha(), s.tipo(), s.descripcion(), s.proximaAccion(), s.fechaProxima(), s.hecha(), s.usuario()) : s;
        SEGUIMIENTO.guardar(g);
        Sesion.anotar("Seguimiento " + g.tipo() + " registrado" + (g.oportunidadId() == null ? "" : " en la oportunidad " + g.oportunidadId()));
        return g;
    }

    /** Recordatorios pendientes: no hechos y con fecha próxima hasta hoy incluido. */
    public static List<Seguimiento> pendientesHoy() throws IOException {
        String hoy = hoy();
        return SEGUIMIENTO.todos().stream()
                .filter(s -> !s.hecha() && s.fechaProxima() != null && !s.fechaProxima().isBlank()
                        && s.fechaProxima().compareTo(hoy) <= 0)
                .toList();
    }

    /** Apunte automático en el seguimiento cuando cambia algo del ciclo. */
    private static void sistema(Long oportunidad, Long presupuesto, String texto) throws IOException {
        SEGUIMIENTO.guardar(new Seguimiento(SEGUIMIENTO.nuevoId(), oportunidad, presupuesto, ahora(), "SISTEMA",
                texto, null, null, true, Sesion.usuario()));
    }
}
