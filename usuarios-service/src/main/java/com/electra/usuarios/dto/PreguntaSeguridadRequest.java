package com.electra.usuarios.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Definir o cambiar la pregunta desde el perfil: exige la contraseña actual. */
public record PreguntaSeguridadRequest(
        @NotBlank(message = "La contraseña actual es obligatoria")
        String contrasena,

        @NotBlank(message = "La pregunta de seguridad es obligatoria")
        String pregunta,

        @NotBlank(message = "La respuesta de seguridad es obligatoria")
        @Size(min = 3, max = 50, message = "La respuesta debe tener entre 3 y 50 caracteres")
        String respuesta) {
}
