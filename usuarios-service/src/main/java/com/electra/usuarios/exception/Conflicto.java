package com.electra.usuarios.exception;

import org.springframework.http.HttpStatus;

public class Conflicto extends ErrorNegocio {

    public Conflicto(String mensaje) {
        super(HttpStatus.CONFLICT, mensaje);
    }
}
