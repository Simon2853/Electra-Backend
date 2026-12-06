package com.electra.usuarios.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Cambios que un administrador hace a una cuenta. La contraseña es opcional: si llega vacía o null,
 * se conserva la actual.
 */
public record CuentaRequest(
        @Schema(description = "Login nuevo (puede ser el mismo)", example = "camila.rojas@demo.cl")
        @NotBlank(message = "El usuario es obligatorio")
        @Size(max = 100, message = "El usuario admite hasta 100 caracteres")
        @Pattern(regexp = "^[A-Za-z0-9._-]+(@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+)?$",
                message = "El usuario solo admite letras, números, punto, guion o guion bajo; si lleva @ debe ser un correo válido (nombre@dominio.cl)")
        String usuario,

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 100, message = "El nombre admite hasta 100 caracteres")
        String nombre,

        @Schema(description = "Contraseña nueva; vacía para no cambiarla", example = "Nueva#2026")
        @Size(max = 20, message = "La contraseña admite hasta 20 caracteres")
        String contrasena,

        @Schema(description = "Login de quien hace el cambio; debe ser administrador", example = "admin@demo.cl")
        @NotBlank(message = "El solicitante es obligatorio")
        String solicitante) {
}
