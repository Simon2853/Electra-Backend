package com.electra.archivos.exception;

import org.springframework.http.HttpStatus;

/** El archivo no es una imagen JPEG, PNG o WebP. */
public class TipoNoSoportado extends ErrorNegocio {

    public TipoNoSoportado(String mensaje) {
        super(HttpStatus.UNSUPPORTED_MEDIA_TYPE, mensaje);
    }
}
