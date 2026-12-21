package util;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

/** La API trabaja en euros con 2 decimales (en MongoDB serían NumberDecimal). */
public final class Dinero {
    private Dinero() {}

    public static String formatear(BigDecimal euros) {
        return NumberFormat.getCurrencyInstance(Locale.of("es", "ES"))
                .format(euros == null ? BigDecimal.ZERO : euros);
    }

    /** Acepta "19,90", "19.90" o "1.234,50". Lanza NumberFormatException si no es un número. */
    public static BigDecimal leer(String texto) {
        String t = texto.trim().replace("€", "").replace(" ", "");
        if (t.contains(",")) t = t.replace(".", "").replace(",", ".");
        return new BigDecimal(t).setScale(2, java.math.RoundingMode.HALF_UP);
    }
}
