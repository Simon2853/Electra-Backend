package com.electra.usuarios.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record RolRequest(
        @Schema(example = "supervisor")
        @NotBlank(message = "El rol es obligatorio")
        String rol) {
}
