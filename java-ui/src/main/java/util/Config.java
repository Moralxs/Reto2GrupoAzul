package util;

import java.io.IOException;
import java.nio.file.*;
import java.util.Properties;

/** Lee y guarda ~/.decasport/config.properties (queda fuera de Git: ahí va el token). */
public final class Config {
    public static final Path CARPETA = Path.of(System.getProperty("user.home"), ".decasport");
    private static final Path FICHERO = CARPETA.resolve("config.properties");

    private Config() {}

    public static String get(String clave, String porDefecto) {
        return cargar().getProperty(clave, porDefecto);
    }

    public static void guardar(String clave, String valor) throws IOException {
        Properties p = cargar();
        p.setProperty(clave, valor);
        Files.createDirectories(CARPETA);
        try (var w = Files.newBufferedWriter(FICHERO)) {
            p.store(w, "Configuración de Decasport ERP");
        }
    }

    private static Properties cargar() {
        Properties p = new Properties();
        try (var r = Files.newBufferedReader(FICHERO)) {
            p.load(r);
        } catch (IOException e) {
            // sin fichero: valores por defecto
        }
        return p;
    }
}
