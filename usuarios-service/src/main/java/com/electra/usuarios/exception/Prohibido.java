package com.electra.usuarios.exception;

import org.springframework.http.HttpStatus;

/** Quien hace la solicitud no tiene permiso para hacerla (403). */
public class Prohibido extends ErrorNegocio {

    public Prohibido(String mensaje) {
        super(HttpStatus.FORBIDDEN, mensaje);
    }
}
