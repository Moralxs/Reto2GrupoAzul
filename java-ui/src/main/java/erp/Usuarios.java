package erp;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Usuarios, roles y permisos. La API no tiene endpoint de usuarios, así que viven en memoria.
 * Las contraseñas no están en claro: se guarda la sal y el hash PBKDF2 y se compara en memoria
 * con MessageDigest.isEqual (tiempo constante). Los cambios hechos desde Configuración duran
 * lo que dura la sesión de la aplicación.
 */
public final class Usuarios {
    /** Lo que puede hacer cada rol. Los nombres de rol son los de la colección roles del modelo. */
    public enum Permiso { CRM, PEDIDOS, ESTADO_PEDIDOS, DATOS_MAESTROS, BORRAR, VER_TODO, INFORMES, ACTIVIDAD, CONFIGURACION }

    public enum Rol {
        ADMIN("Administrador", EnumSet.allOf(Permiso.class)),
        VENTAS("Comercial", EnumSet.of(Permiso.CRM, Permiso.PEDIDOS, Permiso.DATOS_MAESTROS, Permiso.INFORMES)),
        ALMACEN("Almacén", EnumSet.of(Permiso.ESTADO_PEDIDOS, Permiso.VER_TODO));

        public final String nombre;
        public final Set<Permiso> permisos;

        Rol(String nombre, Set<Permiso> permisos) {
            this.nombre = nombre;
            this.permisos = permisos;
        }

        @Override public String toString() { return nombre; }
    }

    /** id = usuario_id que se manda a la API al crear clientes y pedidos. */
    public record Cuenta(long id, String usuario, String nombre, Rol rol, String delegacion, String email,
                         String sal, String hash, boolean activo) {
        public boolean puede(Permiso p) { return rol.permisos.contains(p); }

        /** Puede llevar clientes, oportunidades y pedidos. */
        public boolean esComercial() { return activo && rol.permisos.contains(Permiso.CRM); }

        @Override public String toString() { return nombre; }
    }

    private static final int ITERACIONES = 120_000;
    private static final int MAX_INTENTOS = 3;
    private static final long BLOQUEO_MS = 30_000;

    // Contraseñas iniciales (cámbialas en Configuración): admin/Admin2026!, iker/Iker2026!, leire/Leire2026!
    private static final List<Cuenta> CUENTAS = new ArrayList<>(List.of(
            new Cuenta(1, "iker", "Iker", Rol.VENTAS, "Gipuzkoa", "iker@decasport.example",
                    "WTIwFlfZeVG0EtAPOZ/dXw==", "bpQMd+y8Ky/ukE5971MQRtu6r7dN+ul6cM5HZ6SV2dc=", true),
            new Cuenta(2, "leire", "Leire", Rol.VENTAS, "Gipuzkoa", "leire@decasport.example",
                    "AwcpKqFzFRK12ysAA8J/FA==", "+rPEcisl4Kw+TRoE/a51rF3g1Jed4gR9LYfvq9nJF7I=", true),
            new Cuenta(3, "admin", "Administración", Rol.ADMIN, "Gipuzkoa", "admin@decasport.example",
                    "TwzdEGNSQUzguHV0mRCpDg==", "zK+0Ps5bMfaQ1ETSHH6AnjAOoVyFMlM7YWeqYsW0jxc=", true)));

    private static int fallos;
    private static long bloqueadoHasta;

    private Usuarios() {}

    public static synchronized List<Cuenta> todas() {
        return List.copyOf(CUENTAS);
    }

    public static List<Cuenta> comerciales() {
        return todas().stream().filter(Cuenta::esComercial).toList();
    }

    public static Optional<Cuenta> porId(long id) {
        return todas().stream().filter(c -> c.id() == id).findFirst();
    }

    /**
     * Comprueba usuario y contraseña. Tras 3 fallos seguidos bloquea el acceso 30 segundos.
     * @throws SecurityException con un mensaje para mostrar al usuario
     */
    public static synchronized Cuenta autenticar(String usuario, char[] clave) {
        long ahora = System.currentTimeMillis();
        if (ahora < bloqueadoHasta)
            throw new SecurityException("Demasiados intentos. Espera " + ((bloqueadoHasta - ahora) / 1000 + 1) + " s.");
        Optional<Cuenta> c = CUENTAS.stream().filter(x -> x.usuario().equalsIgnoreCase(usuario.trim())).findFirst();
        // Se calcula el hash aunque el usuario no exista, para no dar pistas por el tiempo de respuesta
        String sal = c.map(Cuenta::sal).orElse("AAAAAAAAAAAAAAAAAAAAAA==");
        boolean ok = c.isPresent() && iguales(hash(clave, sal), c.get().hash());
        if (ok && !c.get().activo()) throw new SecurityException("El usuario está desactivado. Habla con administración.");
        if (!ok) {
            if (++fallos >= MAX_INTENTOS) {
                bloqueadoHasta = ahora + BLOQUEO_MS;
                fallos = 0;
                throw new SecurityException("Usuario o contraseña incorrectos. Acceso bloqueado 30 s.");
            }
            throw new SecurityException("Usuario o contraseña incorrectos (intento " + fallos + " de " + MAX_INTENTOS + ").");
        }
        fallos = 0;
        return c.get();
    }

    /** Alta o modificación (por id; id 0 = alta). clave null = no cambiar la contraseña. */
    public static synchronized Cuenta guardar(Cuenta datos, char[] clave) {
        if (datos.usuario().isBlank() || datos.nombre().isBlank()) throw new IllegalArgumentException("Usuario y nombre son obligatorios.");
        boolean repetido = CUENTAS.stream().anyMatch(c -> c.id() != datos.id() && c.usuario().equalsIgnoreCase(datos.usuario()));
        if (repetido) throw new IllegalArgumentException("Ya existe el usuario " + datos.usuario() + ".");
        Optional<Cuenta> antes = CUENTAS.stream().filter(c -> c.id() == datos.id()).findFirst();
        String sal = antes.map(Cuenta::sal).orElse(null), hash = antes.map(Cuenta::hash).orElse(null);
        if (clave != null && clave.length > 0) {
            validarClave(clave);
            sal = nuevaSal();
            hash = hash(clave, sal);
        } else if (antes.isEmpty()) {
            throw new IllegalArgumentException("Pon una contraseña al usuario nuevo.");
        }
        long id = antes.isPresent() ? datos.id() : CUENTAS.stream().mapToLong(Cuenta::id).max().orElse(0) + 1;
        Cuenta nueva = new Cuenta(id, datos.usuario().trim(), datos.nombre().trim(), datos.rol(), datos.delegacion(),
                datos.email(), sal, hash, datos.activo());
        if (antes.isPresent() && antes.get().rol() == Rol.ADMIN && (nueva.rol() != Rol.ADMIN || !nueva.activo())
                && CUENTAS.stream().filter(c -> c.rol() == Rol.ADMIN && c.activo()).count() == 1)
            throw new IllegalArgumentException("Tiene que quedar al menos un administrador activo.");
        CUENTAS.removeIf(c -> c.id() == id);
        CUENTAS.add(nueva);
        CUENTAS.sort((a, b) -> Long.compare(a.id(), b.id()));
        return nueva;
    }

    /** Mínimo 8 caracteres, con letras y números. */
    public static void validarClave(char[] clave) {
        String s = new String(clave);
        if (s.length() < 8 || !s.matches(".*\\d.*") || !s.matches(".*[A-Za-z].*"))
            throw new IllegalArgumentException("La contraseña necesita al menos 8 caracteres, con letras y números.");
    }

    static String hash(char[] clave, String salBase64) {
        try {
            byte[] h = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(new PBEKeySpec(clave, Base64.getDecoder().decode(salBase64), ITERACIONES, 256)).getEncoded();
            return Base64.getEncoder().encodeToString(h);
        } catch (java.security.GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String nuevaSal() {
        byte[] sal = new byte[16];
        new SecureRandom().nextBytes(sal);
        return Base64.getEncoder().encodeToString(sal);
    }

    private static boolean iguales(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(), b.getBytes());
    }
}
