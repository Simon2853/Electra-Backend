package com.electra.usuarios.exception;

import java.util.Map;
import org.springframework.http.HttpStatus;

/** Demasiados intentos fallidos (429). Retry-After indica en cuántos segundos se puede volver a intentar. */
public class Bloqueado extends ErrorNegocio {

    private final long segundos;

    public Bloqueado(long segundos) {
        super(HttpStatus.TOO_MANY_REQUESTS,
                "Demasiados intentos fallidos. Vuelve a intentarlo en " + (segundos + 59) / 60 + " minutos",
                Map.of("Retry-After", String.valueOf(segundos)));
        this.segundos = segundos;
    }

    public long getSegundos() {
        return segundos;
    }
}
