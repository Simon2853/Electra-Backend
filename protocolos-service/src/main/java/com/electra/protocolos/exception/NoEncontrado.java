package com.electra.protocolos.exception;

import org.springframework.http.HttpStatus;

public class NoEncontrado extends ErrorNegocio {

    public NoEncontrado(String mensaje) {
        super(HttpStatus.NOT_FOUND, mensaje);
    }
}
