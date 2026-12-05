package com.electra.usuarios.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/** Cambio de rol: solo lo puede hacer un administrador, y nunca sobre su propia cuenta. */
public record RolRequest(
        @Schema(example = "supervisor")
        @NotBlank(message = "El rol es obligatorio")
        String rol,

        @Schema(description = "Login de quien hace el cambio; debe ser administrador", example = "admin@demo.cl")
        @NotBlank(message = "El solicitante es obligatorio")
        String solicitante) {
}
