package com.electra.pruebas.client;

/** Lo que este servicio necesita saber de una cuenta (es parte de la respuesta de usuarios-service). */
public record UsuarioRemoto(String usuario, String rol, boolean veRegistrosDeTodos, long creadaEn) {
}
