package util;

import java.io.IOException;

/** Datos de la empresa (Configuración > Empresa). Se guardan en config.properties junto a la conexión. */
public final class Empresa {
    private Empresa() {}

    public static String nombre() { return Config.get("empresa.nombre", "Decasport"); }
    public static String delegacion() { return Config.get("empresa.delegacion", "Gipuzkoa"); }
    public static String direccion() { return Config.get("empresa.direccion", "Berio Pasealekua 50, 20018 Donostia / San Sebastián"); }
    public static String telefono() { return Config.get("empresa.telefono", "943 000 000"); }
    public static String email() { return Config.get("empresa.email", "gipuzkoa@decasport.example"); }
    public static String cif() { return Config.get("empresa.cif", "B48000000"); }

    public static void guardar(String nombre, String delegacion, String direccion, String telefono, String email, String cif)
            throws IOException {
        if (nombre.isBlank()) throw new IllegalArgumentException("El nombre de la empresa es obligatorio.");
        if (!email.isBlank() && !email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+"))
            throw new IllegalArgumentException("El email no tiene un formato válido.");
        Config.guardar("empresa.nombre", nombre.trim());
        Config.guardar("empresa.delegacion", delegacion.trim());
        Config.guardar("empresa.direccion", direccion.trim());
        Config.guardar("empresa.telefono", telefono.trim());
        Config.guardar("empresa.email", email.trim());
        Config.guardar("empresa.cif", cif.trim());
    }
}
