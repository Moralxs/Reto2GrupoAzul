package interfaz;

import api.ApiClient;
import modelo.Cliente;
import modelo.Partner;

/** Pantallas de mantenimiento conectadas a la API. */
final class Modulos {
    static CrudPanel<Partner> partners() {
        return new CrudPanel<>("Partners",
                new String[]{"CIF", "Nombre"},
                () -> new ApiClient().listarPartners(),
                p -> new Object[]{p.cif(), p.nombre()},
                new String[]{"CIF", "Nombre"},
                p -> new String[]{p.cif(), p.nombre()},
                (original, v) -> {
                    var api = new ApiClient();
                    var nuevo = new Partner(0, v[0], v[1]);
                    if (original == null) api.crearPartner(nuevo);
                    else api.actualizarPartner(original.id(), nuevo);
                },
                p -> new ApiClient().eliminarPartner(p.id()));
    }

    static CrudPanel<Cliente> clientes() {
        return new CrudPanel<>("Clientes",
                new String[]{"Razón social", "NIF", "Email", "Teléfono", "Dirección"},
                () -> new ApiClient().listarClientes(),
                c -> new Object[]{c.razonSocial(), c.nif(), c.email(), c.telefono(), c.direccion()},
                new String[]{"Razón social", "NIF", "Email", "Teléfono", "Dirección"},
                c -> new String[]{c.razonSocial(), c.nif(), c.email(), c.telefono(), c.direccion()},
                (original, v) -> {
                    var api = new ApiClient();
                    var nuevo = new Cliente(0, v[0], v[1], v[2], v[3], v[4]);
                    if (original == null) api.crearCliente(nuevo);
                    else api.actualizarCliente(original.id(), nuevo);
                },
                c -> new ApiClient().eliminarCliente(c.id()));
    }
}
