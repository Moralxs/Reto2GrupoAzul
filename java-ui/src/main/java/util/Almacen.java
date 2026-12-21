package util;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.io.IOException;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.ToLongFunction;

/**
 * Lista de registros guardada en ~/.decasport/erp/&lt;nombre&gt;.json.
 * La usan oportunidades, presupuestos y seguimiento, que no van a la API: solo el pedido final se envía.
 * Igual que en la API, se escribe a un .tmp y se renombra para no dejar el fichero a medias.
 */
public final class Almacen<T> {
    private static final ObjectMapper JSON = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    private final Path fichero;
    private final Class<T> tipo;
    private final ToLongFunction<T> id;

    public Almacen(String nombre, Class<T> tipo, ToLongFunction<T> id) {
        this.fichero = Config.CARPETA.resolve("erp").resolve(nombre + ".json");
        this.tipo = tipo;
        this.id = id;
    }

    public synchronized List<T> todos() throws IOException {
        if (!Files.exists(fichero)) return new ArrayList<>();
        return new ArrayList<>(JSON.readValue(fichero.toFile(),
                JSON.getTypeFactory().constructCollectionType(List.class, tipo)));
    }

    public synchronized Optional<T> buscar(long clave) throws IOException {
        return todos().stream().filter(t -> id.applyAsLong(t) == clave).findFirst();
    }

    /** Siguiente id: máximo + 1 guardado en un contador que solo sube (un id borrado no se reutiliza). */
    public synchronized long nuevoId() throws IOException {
        Path contador = fichero.resolveSibling(fichero.getFileName() + ".id");
        long ultimo = Files.exists(contador) ? Long.parseLong(Files.readString(contador).trim()) : 0;
        for (T t : todos()) ultimo = Math.max(ultimo, id.applyAsLong(t));
        escribir(contador, String.valueOf(ultimo + 1));
        return ultimo + 1;
    }

    /** Inserta o sustituye (por id). */
    public synchronized void guardar(T registro) throws IOException {
        List<T> lista = todos();
        lista.removeIf(t -> id.applyAsLong(t) == id.applyAsLong(registro));
        lista.add(registro);
        lista.sort((a, b) -> Long.compare(id.applyAsLong(a), id.applyAsLong(b)));
        escribir(fichero, JSON.writeValueAsString(lista));
    }

    public synchronized void eliminar(long clave) throws IOException {
        List<T> lista = todos();
        lista.removeIf(t -> id.applyAsLong(t) == clave);
        escribir(fichero, JSON.writeValueAsString(lista));
    }

    private static void escribir(Path destino, String contenido) throws IOException {
        Files.createDirectories(destino.getParent());
        Path tmp = destino.resolveSibling(destino.getFileName() + ".tmp");
        Files.writeString(tmp, contenido);
        Files.move(tmp, destino, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }
}
