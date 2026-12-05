package com.electra.protocolos.exception;

import org.springframework.http.HttpStatus;

/** Otro microservicio (usuarios o pruebas) no respondió: el problema no es de la solicitud. */
public class ServicioNoDisponible extends ErrorNegocio {

    public ServicioNoDisponible(String mensaje) {
        super(HttpStatus.SERVICE_UNAVAILABLE, mensaje);
    }
}
