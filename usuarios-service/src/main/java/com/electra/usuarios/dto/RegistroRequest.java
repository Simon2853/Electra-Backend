package com.electra.usuarios.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Datos para crear una cuenta. Las validaciones se revisan antes de llegar al servicio; si fallan se
 * responde 400 con el error de cada campo.
 *
 * No trae rol: toda cuenta nueva parte como técnico y solo un administrador puede cambiarlo
 * (PUT /api/usuarios/{usuario}/rol). Si un cliente igual envía "rol", se ignora.
 */
public record RegistroRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 100, message = "El nombre admite hasta 100 caracteres")
        String nombre,

        @NotBlank(message = "El usuario es obligatorio")
        @Size(max = 100, message = "El usuario admite hasta 100 caracteres")
        String usuario,

        @NotBlank(message = "La contraseña es obligatoria")
        @Size(min = 8, max = 20, message = "La contraseña debe tener entre 8 y 20 caracteres")
        String contrasena,

        @Schema(description = "Una de las preguntas del catálogo", example = "¿Cuál fue el nombre de tu primera mascota?")
        @NotBlank(message = "La pregunta de seguridad es obligatoria")
        String pregunta,

        @NotBlank(message = "La respuesta de seguridad es obligatoria")
        @Size(min = 3, max = 50, message = "La respuesta debe tener entre 3 y 50 caracteres")
        String respuesta) {
}
