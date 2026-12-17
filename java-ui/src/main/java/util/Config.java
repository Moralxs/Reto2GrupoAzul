package util;

import java.io.IOException;
import java.nio.file.*;
import java.util.Properties;

/** Lee ~/.decasport/config.properties (queda fuera de Git). */
public final class Config {
    public static final Path CARPETA = Path.of(System.getProperty("user.home"), ".decasport");

    public static String get(String clave, String porDefecto) {
        Properties p = new Properties();
        try (var r = Files.newBufferedReader(CARPETA.resolve("config.properties"))) {
            p.load(r);
        } catch (IOException e) {
            return porDefecto;
        }
        return p.getProperty(clave, porDefecto);
    }
}
