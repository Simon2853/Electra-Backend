package com.electra.protocolos.exception;

import java.util.Map;

/** Cuerpo de toda respuesta de error: la app muestra el mensaje y, si hay, el error de cada campo. */
public record RespuestaError(int estado, String mensaje, Map<String, String> campos) {

    public RespuestaError(int estado, String mensaje) {
        this(estado, mensaje, Map.of());
    }
}
