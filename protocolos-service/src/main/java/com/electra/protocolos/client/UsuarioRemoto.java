package com.electra.protocolos.client;

/** Lo que este servicio necesita de una cuenta (parte de la respuesta de usuarios-service). */
public record UsuarioRemoto(String usuario, String nombre, String rol, boolean veRegistrosDeTodos, long creadaEn) {

    /** Mismos permisos que Rol en la app: el técnico crea, el supervisor formaliza, el admin hace todo. */
    public boolean puedeCrearProtocolos() {
        return "tecnico".equals(rol) || "admin".equals(rol);
    }

    public boolean puedeFormalizar() {
        return "supervisor".equals(rol) || "admin".equals(rol);
    }

    /** El auditor es de solo lectura: no modifica observaciones. */
    public boolean puedeEditarObservaciones() {
        return !"auditor".equals(rol);
    }
}
