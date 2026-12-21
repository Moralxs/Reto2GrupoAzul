package interfaz;

import java.util.List;

/**
 * Comerciales (usuarios de la app). La API todavía no tiene endpoint de usuarios, así que viven aquí.
 * El id es el usuario_id que se manda a la API al crear clientes y pedidos.
 */
final class Comerciales {
    record Comercial(long id, String usuario, String nombre, String delegacion, String email) {
        @Override public String toString() { return nombre; }
    }

    static final List<Comercial> TODOS = List.of(
            new Comercial(1, "iker", "Iker", "Bizkaia", "iker@ejemplo.com"),
            new Comercial(2, "leire", "Leire", "Bizkaia", "leire@ejemplo.com"));

    static final String[] COLUMNAS = {"Id", "Usuario", "Nombre", "Delegación", "Email"};

    static Object[][] filas() {
        return TODOS.stream().map(c -> new Object[]{c.id(), c.usuario(), c.nombre(), c.delegacion(), c.email()})
                .toArray(Object[][]::new);
    }

    static List<String> nombres() {
        return TODOS.stream().map(Comercial::nombre).toList();
    }

    static Comercial porId(long id) {
        return TODOS.stream().filter(c -> c.id() == id).findFirst().orElse(TODOS.get(0));
    }

    static String nombre(long id) {
        return TODOS.stream().filter(c -> c.id() == id).map(Comercial::nombre).findFirst().orElse("Usuario " + id);
    }

    /** Busca por usuario o nombre (sin mayúsculas). */
    static java.util.Optional<Comercial> buscar(String texto) {
        return TODOS.stream().filter(c -> c.usuario().equalsIgnoreCase(texto) || c.nombre().equalsIgnoreCase(texto))
                .findFirst();
    }

    static Comercial[] array() {
        return TODOS.toArray(Comercial[]::new);
    }

    private Comerciales() {}

}
