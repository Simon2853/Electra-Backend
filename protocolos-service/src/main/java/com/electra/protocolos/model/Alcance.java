package com.electra.protocolos.model;

/**
 * Qué protocolos le corresponden a quien consulta (la misma regla que pruebas-service):
 * - el técnico solo ve los que creó él;
 * - supervisor y administrador ven los de todos, desde que se creó su cuenta.
 */
public record Alcance(String usuario, boolean veTodo, long desde) {

    /** Filtro por creador para la consulta: null = sin filtro. */
    public String creador() {
        return veTodo ? null : usuario;
    }

    /** Filtro por fecha de creación para la consulta: null = sin filtro. */
    public Long creadosDesde() {
        return veTodo ? desde : null;
    }

    public boolean puedeVer(Protocolo protocolo) {
        return veTodo ? protocolo.getCreadoEn() >= desde : protocolo.getCreadoPor().equals(usuario);
    }
}
