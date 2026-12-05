package com.electra.usuarios.exception;

import java.util.Map;
import org.springframework.http.HttpStatus;

/** Respuesta de seguridad incorrecta (401). Informa cuántos intentos quedan antes del bloqueo. */
public class VerificacionFallida extends ErrorNegocio {

    public static final String CABECERA_INTENTOS = "X-Intentos-Restantes";

    private final int intentosRestantes;

    public VerificacionFallida(int intentosRestantes) {
        super(HttpStatus.UNAUTHORIZED, "No pudimos verificar tu identidad",
                Map.of(CABECERA_INTENTOS, String.valueOf(intentosRestantes)));
        this.intentosRestantes = intentosRestantes;
    }

    public int getIntentosRestantes() {
        return intentosRestantes;
    }
}
