package com.electra.protocolos.model;

import java.util.Optional;

/** "#000123" a partir del id; también normaliza lo que llega en la URL ("123", "000123" o "#000123"). */
public final class NumeroProtocolo {

    private NumeroProtocolo() {
    }

    public static String desdeId(long id) {
        return "#" + String.format("%06d", id);
    }

    /** Vacío si el texto no es un número de protocolo válido (mayor que cero). */
    public static Optional<String> normalizar(String texto) {
        String limpio = texto.trim();
        if (limpio.startsWith("#")) {
            limpio = limpio.substring(1);
        }
        try {
            long id = Long.parseLong(limpio);
            return id > 0 ? Optional.of(desdeId(id)) : Optional.empty();
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }
}
