package com.electra.pruebas.client;

/** Lo que este servicio necesita saber de una cuenta (es parte de la respuesta de usuarios-service). */
public record UsuarioRemoto(String usuario, String rol, boolean veRegistrosDeTodos, long creadaEn) {

    /** Mismos permisos que Rol en la app: solo el técnico y el administrador registran pruebas. */
    public boolean puedeRegistrarPruebas() {
        return "tecnico".equals(rol) || "admin".equals(rol);
    }
}
