package interfaz;

import api.ApiClient;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import modelo.Cliente;
import modelo.Producto;

/** Clientes y productos de la API, que usan los desplegables de oportunidades, presupuestos y pedidos. */
record Datos(List<Cliente> clientes, List<Producto> productos) {
    /** Bloquea: llamar dentro de UI.enSegundoPlano. */
    static Datos cargar() throws Exception {
        var api = new ApiClient();
        return new Datos(api.listarClientes(), api.listarProductos());
    }

    /** Igual, pero si la API no responde devuelve listas vacías: lo local sigue funcionando. */
    static Datos cargarOVacio() {
        try {
            return cargar();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            // API apagada: se muestra «Cliente N» en vez del nombre
        }
        return new Datos(List.of(), List.of());
    }

    Map<Long, Cliente> clientesPorId() {
        return clientes.stream().collect(Collectors.toMap(Cliente::id, Function.identity(), (a, b) -> a));
    }

    Map<Long, Producto> productosPorId() {
        return productos.stream().collect(Collectors.toMap(Producto::id, Function.identity(), (a, b) -> a));
    }

    String cliente(long id) {
        return clientes.stream().filter(c -> c.id() == id).map(Cliente::razonSocial).findFirst().orElse("Cliente " + id);
    }

    List<UI.Opcion<Long>> opcionesClientes() {
        return clientes.stream().map(c -> new UI.Opcion<>(c.id(), c.razonSocial() + " (" + c.nif() + ")")).toList();
    }
}
