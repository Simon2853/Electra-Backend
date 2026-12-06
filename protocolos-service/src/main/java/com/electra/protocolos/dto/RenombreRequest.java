package com.electra.protocolos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Nuevo login de la cuenta que un administrador renombró en usuarios-service. */
public record RenombreRequest(
        @NotBlank(message = "El nuevo usuario es obligatorio")
        @Size(max = 100, message = "El usuario admite hasta 100 caracteres")
        String nuevo) {
}
