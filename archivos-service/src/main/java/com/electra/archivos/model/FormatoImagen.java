package com.electra.archivos.model;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Optional;

/** Formatos aceptados, reconocidos por sus primeros bytes (la "firma" del archivo). */
public enum FormatoImagen {
    JPEG("image/jpeg", "jpg"),
    PNG("image/png", "png"),
    WEBP("image/webp", "webp");

    private static final byte[] WEBP_MARCA = "WEBP".getBytes(StandardCharsets.US_ASCII);

    private final String tipoContenido;
    private final String extension;

    FormatoImagen(String tipoContenido, String extension) {
        this.tipoContenido = tipoContenido;
        this.extension = extension;
    }

    public String tipoContenido() {
        return tipoContenido;
    }

    public String extension() {
        return extension;
    }

    /**
     * Se revisa el contenido real y no la extensión ni el Content-Type que manda el cliente,
     * porque ambos se pueden falsificar (p. ej. un .exe renombrado a .jpg).
     */
    public static Optional<FormatoImagen> detectar(byte[] bytes) {
        if (empiezaCon(bytes, 0xFF, 0xD8, 0xFF)) {
            return Optional.of(JPEG);
        }
        if (empiezaCon(bytes, 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)) {
            return Optional.of(PNG);
        }
        if (bytes.length >= 12 && empiezaCon(bytes, 0x52, 0x49, 0x46, 0x46) // "RIFF"
                && Arrays.equals(Arrays.copyOfRange(bytes, 8, 12), WEBP_MARCA)) {
            return Optional.of(WEBP);
        }
        return Optional.empty();
    }

    private static boolean empiezaCon(byte[] bytes, int... firma) {
        if (bytes.length < firma.length) {
            return false;
        }
        for (int i = 0; i < firma.length; i++) {
            if (bytes[i] != (byte) firma[i]) {
                return false;
            }
        }
        return true;
    }
}
