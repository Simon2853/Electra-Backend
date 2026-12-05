package com.electra.archivos.exception;

/** Cuerpo de toda respuesta de error: la app muestra el mensaje. */
public record RespuestaError(int estado, String mensaje) {
}
