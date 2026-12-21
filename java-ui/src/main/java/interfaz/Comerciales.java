package interfaz;

import erp.Usuarios;
import erp.Usuarios.Cuenta;
import java.util.List;

/** Comerciales = usuarios con permiso de CRM (ver erp.Usuarios). Atajos para desplegables y tablas. */
final class Comerciales {
    static final String[] COLUMNAS = {"Id", "Usuario", "Nombre", "Rol", "Delegación", "Email", "Activo"};

    private Comerciales() {}

    static Object[][] filas() {
        return Usuarios.todas().stream().map(c -> new Object[]{c.id(), c.usuario(), c.nombre(), c.rol(),
                c.delegacion(), c.email(), c.activo() ? "Sí" : "No"}).toArray(Object[][]::new);
    }

    static List<Cuenta> todos() {
        return Usuarios.comerciales();
    }

    static List<String> nombres() {
        return todos().stream().map(Cuenta::nombre).toList();
    }

    static Cuenta porId(long id) {
        return Usuarios.porId(id).orElse(todos().get(0));
    }

    static String nombre(long id) {
        return Usuarios.porId(id).map(Cuenta::nombre).orElse("Usuario " + id);
    }

    static Cuenta[] array() {
        return todos().toArray(Cuenta[]::new);
    }
}
