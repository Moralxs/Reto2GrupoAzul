package util;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

/** Los importes se guardan en céntimos. */
public final class Dinero {
    public static String formatear(long centimos) {
        return NumberFormat.getCurrencyInstance(Locale.of("es", "ES"))
                .format(BigDecimal.valueOf(centimos, 2));
    }
}
