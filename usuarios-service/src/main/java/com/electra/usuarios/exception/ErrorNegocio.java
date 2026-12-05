package com.electra.usuarios.exception;

import java.util.Map;
import org.springframework.http.HttpStatus;

/**
 * Error de negocio con el código HTTP que le corresponde; lo traduce {@link ManejadorErrores}.
 * Las cabeceras viajan en la respuesta (p. ej. Retry-After), así la app no tiene que leer el cuerpo.
 */
public class ErrorNegocio extends RuntimeException {

    private final HttpStatus estado;
    private final Map<String, String> cabeceras;

    public ErrorNegocio(HttpStatus estado, String mensaje) {
        this(estado, mensaje, Map.of());
    }

    public ErrorNegocio(HttpStatus estado, String mensaje, Map<String, String> cabeceras) {
        super(mensaje);
        this.estado = estado;
        this.cabeceras = cabeceras;
    }

    public HttpStatus getEstado() {
        return estado;
    }

    public Map<String, String> getCabeceras() {
        return cabeceras;
    }
}
