package com.electra.usuarios.exception;

import org.springframework.http.HttpStatus;

public class NoEncontrado extends ErrorNegocio {

    public NoEncontrado(String mensaje) {
        super(HttpStatus.NOT_FOUND, mensaje);
    }
}
