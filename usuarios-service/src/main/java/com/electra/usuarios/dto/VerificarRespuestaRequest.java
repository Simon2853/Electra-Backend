package com.electra.usuarios.dto;

import jakarta.validation.constraints.NotBlank;

/** Paso 1 de la recuperación: comprobar la respuesta sin cambiar nada todavía. */
public record VerificarRespuestaRequest(
        @NotBlank(message = "El usuario es obligatorio")
        String usuario,

        @NotBlank(message = "La respuesta es obligatoria")
        String respuesta) {
}
