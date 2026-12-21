package util;

import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Copia de seguridad de los datos locales (~/.decasport): oportunidades, presupuestos, seguimiento,
 * agenda, configuración y registro. Los pedidos, clientes y productos están en la API y tienen su propia copia.
 * Se genera un .zip con la fecha en el nombre y se comprueba leyéndolo después de escribirlo.
 */
public final class CopiaSeguridad {
    private static final DateTimeFormatter SELLO = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private CopiaSeguridad() {}

    public static String nombreSugerido() {
        return "decasport-copia-" + LocalDateTime.now().format(SELLO) + ".zip";
    }

    /** @return número de ficheros copiados */
    public static int crear(Path destino) throws IOException {
        List<Path> ficheros = ficheros();
        if (ficheros.isEmpty()) throw new IOException("No hay datos locales que copiar todavía.");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(destino))) {
            for (Path f : ficheros) {
                zip.putNextEntry(new ZipEntry(Config.CARPETA.relativize(f).toString().replace('\\', '/')));
                Files.copy(f, zip);
                zip.closeEntry();
            }
        }
        // Verificación: el zip se puede leer y tiene todos los ficheros
        List<String> dentro = contenido(destino);
        if (dentro.size() != ficheros.size()) throw new IOException("La copia está incompleta: revisa el disco.");
        Registro.anotar(Sesion.usuario(), "Copia de seguridad creada: " + destino.getFileName() + " (" + dentro.size() + " ficheros)");
        return dentro.size();
    }

    public static List<String> contenido(Path zipPath) throws IOException {
        List<String> nombres = new ArrayList<>();
        try (ZipInputStream zip = new ZipInputStream(Files.newInputStream(zipPath))) {
            for (ZipEntry e; (e = zip.getNextEntry()) != null; ) nombres.add(e.getName());
        }
        return nombres;
    }

    /**
     * Restaura una copia: antes guarda los datos actuales en otra copia automática, por si acaso.
     * Solo acepta rutas dentro de ~/.decasport (evita «zip slip»).
     */
    public static Path restaurar(Path zipPath) throws IOException {
        List<String> dentro = contenido(zipPath);
        if (dentro.isEmpty()) throw new IOException("El fichero no es una copia válida o está vacío.");
        Path previa = Config.CARPETA.resolve("copias").resolve("antes-de-restaurar-" + LocalDateTime.now().format(SELLO) + ".zip");
        Files.createDirectories(previa.getParent());
        if (!ficheros().isEmpty()) crear(previa);
        try (ZipInputStream zip = new ZipInputStream(Files.newInputStream(zipPath))) {
            for (ZipEntry e; (e = zip.getNextEntry()) != null; ) {
                Path destino = Config.CARPETA.resolve(e.getName()).normalize();
                if (!destino.startsWith(Config.CARPETA)) throw new IOException("Ruta no permitida en la copia: " + e.getName());
                Files.createDirectories(destino.getParent());
                Files.copy(zip, destino, StandardCopyOption.REPLACE_EXISTING);
            }
        }
        Registro.anotar(Sesion.usuario(), "Copia restaurada desde " + zipPath.getFileName());
        return previa;
    }

    private static List<Path> ficheros() throws IOException {
        if (!Files.exists(Config.CARPETA)) return List.of();
        try (Stream<Path> s = Files.walk(Config.CARPETA)) {
            return s.filter(Files::isRegularFile)
                    .filter(p -> !p.startsWith(Config.CARPETA.resolve("copias")))
                    .filter(p -> !p.toString().endsWith(".tmp"))
                    .toList();
        }
    }
}
