package com.electra.usuarios.dto;

import com.electra.usuarios.model.Usuario;
import io.swagger.v3.oas.annotations.media.Schema;

/** Datos públicos de una cuenta: nunca incluye la contraseña, la respuesta de seguridad ni sus hashes. */
public record UsuarioResponse(
        long id,
        String usuario,
        String nombre,

        @Schema(example = "tecnico")
        String rol,

        @Schema(description = "true si el rol puede ver pruebas y protocolos de otros usuarios")
        boolean veRegistrosDeTodos,

        AvatarDto avatar,

        @Schema(description = "Creación de la cuenta en epoch milisegundos")
        long creadaEn,

        @Schema(description = "true si la cuenta tiene pregunta de seguridad (sin ella no se puede recuperar la contraseña)")
        boolean tienePregunta) {

    public static UsuarioResponse de(Usuario u) {
        return new UsuarioResponse(
                u.getId() == null ? 0 : u.getId(),
                u.getUsuario(),
                u.getNombre(),
                u.getRol().clave(),
                u.getRol().veRegistrosDeTodos(),
                new AvatarDto(u.getAvatarColor(), u.getAvatarFondo(), u.getAvatarFoto()),
                u.getCreadaEn(),
                u.tienePregunta());
    }
}
