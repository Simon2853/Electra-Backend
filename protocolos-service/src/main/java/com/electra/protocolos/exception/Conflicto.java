package com.electra.protocolos.exception;

import org.springframework.http.HttpStatus;

/** La acción choca con el estado actual (p. ej. modificar un protocolo ya formalizado). */
public class Conflicto extends ErrorNegocio {

    public Conflicto(String mensaje) {
        super(HttpStatus.CONFLICT, mensaje);
    }
}
