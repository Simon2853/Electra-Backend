package com.electra.pruebas.exception;

import org.springframework.http.HttpStatus;

public class SolicitudInvalida extends ErrorNegocio {

    public SolicitudInvalida(String mensaje) {
        super(HttpStatus.BAD_REQUEST, mensaje);
    }
}
