package com.electra.usuarios.client;

/** Cuerpo del aviso de cambio de login: el login nuevo de la cuenta. */
public record Renombre(String nuevo) {

    /** Respuesta de cada microservicio: cuántos registros cambiaron. */
    public record Resultado(int actualizados) {
    }
}
