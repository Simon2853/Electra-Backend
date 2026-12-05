package com.electra.usuarios.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Paso 2: la respuesta se vuelve a comprobar junto con la contraseña nueva (el servidor no guarda estado entre pasos). */
public record RestablecerRequest(
        @NotBlank(message = "El usuario es obligatorio")
        String usuario,

        @NotBlank(message = "La respuesta es obligatoria")
        String respuesta,

        @NotBlank(message = "La contraseña nueva es obligatoria")
        @Size(min = 8, max = 20, message = "La contraseña debe tener entre 8 y 20 caracteres")
        String nueva) {
}
