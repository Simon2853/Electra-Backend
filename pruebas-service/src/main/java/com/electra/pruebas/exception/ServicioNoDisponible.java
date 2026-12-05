package com.electra.pruebas.exception;

import org.springframework.http.HttpStatus;

/** usuarios-service no respondió: el problema no es de la solicitud, sino de otro servicio. */
public class ServicioNoDisponible extends ErrorNegocio {

    public ServicioNoDisponible(String mensaje) {
        super(HttpStatus.SERVICE_UNAVAILABLE, mensaje);
    }
}
