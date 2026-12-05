package com.electra.pruebas.model;

/**
 * Qué pruebas le corresponden a quien consulta (la misma regla que tenía la app en Alcance.kt):
 * - el técnico solo ve las que creó él;
 * - supervisor y administrador ven las de todos, pero solo desde que se creó su cuenta,
 *   así toda cuenta nueva parte vacía.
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

    public boolean puedeVer(Prueba prueba) {
        return veTodo ? prueba.getCreadoEn() >= desde : prueba.getCreadoPor().equals(usuario);
    }
}
