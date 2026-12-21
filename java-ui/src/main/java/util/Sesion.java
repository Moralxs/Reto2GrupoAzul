package util;

/** Usuario que ha iniciado sesión. usuarioId es el comercial que se manda a la API (usuario_id). */
public final class Sesion {
    private static String usuario = "anónimo";
    private static long usuarioId = 1;

    private Sesion() {}

    public static void iniciar(String nombre, long id) {
        usuario = nombre;
        usuarioId = id;
    }

    public static String usuario() { return usuario; }

    public static long usuarioId() { return usuarioId; }

    /** Atajo para dejar constancia en el registro de actividad. */
    public static void anotar(String accion) {
        Registro.anotar(usuario, accion);
    }
}
