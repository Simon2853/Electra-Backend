package com.electra.usuarios.exception;

import org.springframework.http.HttpStatus;

public class NoAutorizado extends ErrorNegocio {

    public NoAutorizado(String mensaje) {
        super(HttpStatus.UNAUTHORIZED, mensaje);
    }
}
