package com.electra.usuarios.model;

import java.util.Arrays;
import java.util.Optional;

/**
 * Roles de Electra. La clave es lo que viaja en el JSON y se guarda en la app (Rol.clave):
 * no cambiarla.
 */
public enum Rol {
    TECNICO("tecnico"),
    SUPERVISOR("supervisor"),
    ADMINISTRADOR("admin"),
    /** Cliente o inspector externo: consulta todo, pero no crea, modifica ni elimina nada. */
    AUDITOR("auditor");

    public static final Rol POR_DEFECTO = TECNICO;

    private final String clave;

    Rol(String clave) {
        this.clave = clave;
    }

    public String clave() {
        return clave;
    }

    /** Supervisor, auditor y administrador revisan el trabajo de otros, así que ven los registros de todos. */
    public boolean veRegistrosDeTodos() {
        return this != TECNICO;
    }

    /** Vacío si la clave no corresponde a ningún rol. */
    public static Optional<Rol> desdeClave(String clave) {
        return Arrays.stream(values()).filter(rol -> rol.clave.equals(clave)).findFirst();
    }
}
