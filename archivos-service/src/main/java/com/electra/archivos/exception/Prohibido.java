package com.electra.archivos.exception;

import org.springframework.http.HttpStatus;

public class Prohibido extends ErrorNegocio {

    public Prohibido(String mensaje) {
        super(HttpStatus.FORBIDDEN, mensaje);
    }
}
