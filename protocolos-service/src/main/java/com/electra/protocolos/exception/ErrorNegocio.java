package com.electra.protocolos.exception;

import org.springframework.http.HttpStatus;

/** Error de negocio con el código HTTP que le corresponde; lo traduce {@link ManejadorErrores}. */
public class ErrorNegocio extends RuntimeException {

    private final HttpStatus estado;

    public ErrorNegocio(HttpStatus estado, String mensaje) {
        super(mensaje);
        this.estado = estado;
    }

    public HttpStatus getEstado() {
        return estado;
    }
}
