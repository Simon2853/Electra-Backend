package com.electra.usuarios.exception;

import org.springframework.http.HttpStatus;

/** Otro microservicio no respondió y la operación no se pudo completar (503). */
public class ServicioNoDisponible extends ErrorNegocio {

    public ServicioNoDisponible(String mensaje) {
        super(HttpStatus.SERVICE_UNAVAILABLE, mensaje);
    }
}
