package util;

import erp.Usuarios;
import erp.Usuarios.Cuenta;
import erp.Usuarios.Permiso;

/** Usuario que ha iniciado sesión. Su id es el usuario_id que se manda a la API. */
public final class Sesion {
    private static Cuenta cuenta;

    private Sesion() {}

    public static void iniciar(Cuenta c) {
        cuenta = c;
    }

    public static void cerrar() {
        anotar("Cierre de sesión");
        cuenta = null;
    }

    public static boolean activa() { return cuenta != null; }

    public static Cuenta cuenta() {
        if (cuenta == null) throw new IllegalStateException("No hay sesión iniciada.");
        return cuenta;
    }

    public static String usuario() { return cuenta == null ? "anónimo" : cuenta.nombre(); }

    public static long usuarioId() { return cuenta().id(); }

    public static boolean puede(Permiso p) { return cuenta != null && cuenta.puede(p); }

    /** Si no puede ver todo, solo ve lo suyo (oportunidades, presupuestos, seguimiento). */
    public static boolean veTodo() { return puede(Permiso.VER_TODO); }

    /** Refresca la cuenta si un administrador la ha cambiado. */
    public static void refrescar() {
        if (cuenta != null) Usuarios.porId(cuenta.id()).ifPresent(c -> cuenta = c);
    }

    /** Atajo para dejar constancia en el registro de actividad. */
    public static void anotar(String accion) {
        Registro.anotar(usuario(), accion);
    }
}
