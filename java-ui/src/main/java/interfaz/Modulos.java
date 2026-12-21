package interfaz;

import api.ApiClient;
import modelo.Cliente;
import modelo.Partner;
import util.Sesion;

/** Pantallas de mantenimiento conectadas a la API. */
final class Modulos {
    private Modulos() {}

    static CrudPanel<Partner> partners() {
        return new CrudPanel<>("Partners",
                new String[]{"Id", "CIF", "Nombre"},
                () -> new ApiClient().listarPartners(),
                p -> new Object[]{p.id(), p.cif(), p.nombre()},
                new String[]{"CIF (no se cambia al editar)", "Nombre"},
                p -> new String[]{p.cif(), p.nombre()},
                (original, v) -> {
                    if (v[0].isBlank() || v[1].isBlank()) throw new IllegalArgumentException("CIF y nombre son obligatorios.");
                    var api = new ApiClient();
                    var nuevo = new Partner(0, v[0].trim().toUpperCase(), v[1].trim());
                    if (original == null) api.crearPartner(nuevo);
                    else api.actualizarPartner(original.id(), nuevo);
                    Sesion.anotar((original == null ? "Alta" : "Edición") + " del partner " + v[1]);
                },
                p -> {
                    new ApiClient().eliminarPartner(p.id());
                    Sesion.anotar("Baja del partner " + p.nombre());
                });
    }

    static CrudPanel<Cliente> clientes() {
        return new CrudPanel<>("Clientes",
                new String[]{"Id", "Razón social", "NIF", "Email", "Teléfono", "Dirección", "Comercial"},
                () -> new ApiClient().listarClientes(),
                c -> new Object[]{c.id(), c.razonSocial(), c.nif(), c.email(), c.telefono(), c.direccion(),
                        c.usuarioId() == null ? "" : Comerciales.nombre(c.usuarioId())},
                new String[]{"Razón social", "NIF (no se cambia al editar)", "Email", "Teléfono", "Dirección"},
                c -> new String[]{c.razonSocial(), c.nif(), c.email(), c.telefono(), c.direccion()},
                (original, v) -> {
                    if (v[0].isBlank() || v[1].isBlank()) throw new IllegalArgumentException("Razón social y NIF son obligatorios.");
                    if (!v[2].isBlank() && !v[2].matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+"))
                        throw new IllegalArgumentException("El email no es válido (ejemplo: tienda@dominio.es).");
                    if (!v[3].isBlank() && !v[3].replace(" ", "").matches("\\+?\\d{9,15}"))
                        throw new IllegalArgumentException("El teléfono tiene que tener entre 9 y 15 cifras.");
                    var api = new ApiClient();
                    // Un cliente nuevo queda asociado al comercial que lo da de alta (usuario_id)
                    var nuevo = new Cliente(0, v[0], v[1], vacio(v[2]), vacio(v[3]), vacio(v[4]), Sesion.usuarioId());
                    if (original == null) api.crearCliente(nuevo);
                    else api.actualizarCliente(original.id(), nuevo);
                    Sesion.anotar((original == null ? "Alta" : "Edición") + " del cliente " + v[0]);
                },
                c -> {
                    new ApiClient().eliminarCliente(c.id());
                    Sesion.anotar("Baja del cliente " + c.razonSocial());
                });
    }

    private static String vacio(String s) {
        return s == null || s.isBlank() ? null : s;
    }
}
