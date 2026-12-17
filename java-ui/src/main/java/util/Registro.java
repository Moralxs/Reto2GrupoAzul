package util;

import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Registro de uso en texto plano: fecha;usuario;acción */
public final class Registro {
    private static final Path FICHERO = Config.CARPETA.resolve("actividad.log");
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static void anotar(String usuario, String accion) {
        String linea = String.join(";", LocalDateTime.now().format(FORMATO), limpiar(usuario), limpiar(accion));
        try {
            Files.createDirectories(Config.CARPETA);
            Files.writeString(FICHERO, linea + System.lineSeparator(),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.err.println("No se pudo escribir el registro: " + e.getMessage());
        }
    }

    public static List<String> leer() throws IOException {
        return Files.exists(FICHERO) ? Files.readAllLines(FICHERO) : List.of();
    }

    public static void exportarHtml(Path destino) throws IOException {
        StringBuilder h = new StringBuilder("""
                <!DOCTYPE html>
                <html lang="es"><head><meta charset="UTF-8"><title>Actividad</title>
                <style>body{font-family:sans-serif}table{border-collapse:collapse}
                td,th{border:1px solid #ccc;padding:6px 12px;text-align:left}</style></head>
                <body><h1>Registro de actividad</h1>
                <table><tr><th>Fecha</th><th>Usuario</th><th>Acción</th></tr>
                """);
        for (String linea : leer()) {
            h.append("<tr>");
            for (String campo : linea.split(";", 3)) h.append("<td>").append(escapar(campo)).append("</td>");
            h.append("</tr>\n");
        }
        Files.writeString(destino, h.append("</table></body></html>"));
    }

    private static String limpiar(String s) {
        return s.replaceAll("[;\\r\\n]", " ");
    }

    private static String escapar(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
