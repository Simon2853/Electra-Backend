package com.electra.usuarios.dto;

import jakarta.validation.constraints.NotBlank;

/** Paso 1 de la recuperación: pedir la pregunta de seguridad de una cuenta. */
public record PreguntaRequest(
        @NotBlank(message = "El usuario es obligatorio")
        String usuario) {
}
