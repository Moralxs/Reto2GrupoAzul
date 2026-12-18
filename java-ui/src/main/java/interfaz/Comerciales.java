package interfaz;

import java.util.Arrays;
import java.util.List;

/**
 * Datos de comerciales. La API todavía no tiene endpoint para ellos, así que viven aquí:
 * cuando exista, basta con cambiar FILAS por una llamada a ApiClient.
 * Los selectores (Agenda...) y la pantalla Comerciales leen de esta misma clase.
 */
final class Comerciales {
    static final String[] COLUMNAS = {"Número", "Nombre", "Delegación", "Email"};
    static final Object[][] FILAS = {
            {"C01", "Iker", "Gipuzkoa", "iker@ejemplo.com"},
            {"C02", "Leire", "Gipuzkoa", "leire@ejemplo.com"}};

    static List<String> nombres() {
        return Arrays.stream(FILAS).map(f -> String.valueOf(f[1])).toList();
    }
}
