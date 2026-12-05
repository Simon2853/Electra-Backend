package com.electra.usuarios.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

public record AvatarDto(
        @Size(max = 20, message = "El color admite hasta 20 caracteres")
        String color,

        @Size(max = 20, message = "El fondo admite hasta 20 caracteres")
        String fondo,

        @Schema(description = "URL de la foto entregada por archivos-service")
        @Size(max = 500, message = "La URL de la foto admite hasta 500 caracteres")
        String foto) {
}
