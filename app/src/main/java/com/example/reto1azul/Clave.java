package com.example.reto1azul;

import org.bouncycastle.crypto.generators.SCrypt;
import org.bouncycastle.util.encoders.Hex;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;

final class Clave {
    private Clave() {}

    static boolean coincide(String clave, String registro) {
        // Formato del SQL de DecaSport. Acotar el coste antes de reservar memoria.
        if (registro == null || !registro.matches("scrypt\\$32768\\$8\\$3\\$[0-9a-fA-F]{32}\\$[0-9a-fA-F]{128}")) {
            return false;
        }
        String[] campos = registro.split("\\$");
        byte[] entrada = clave.getBytes(StandardCharsets.UTF_8);
        try {
            byte[] calculado = SCrypt.generate(entrada, Hex.decode(campos[4]), 32768, 8, 3, 64);
            return MessageDigest.isEqual(calculado, Hex.decode(campos[5]));
        } finally {
            Arrays.fill(entrada, (byte) 0);
        }
    }
}