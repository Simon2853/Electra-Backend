package com.electra.protocolos.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record EstadoRequest(
        @Schema(example = "Formalizado")
        @NotNull(message = "El estado debe ser 'Registrado en terreno' o 'Formalizado'")
        @Pattern(regexp = "Registrado en terreno|Formalizado", message = "El estado debe ser 'Registrado en terreno' o 'Formalizado'")
        String estado,

        @Schema(description = "Login de quien hace el cambio", example = "jefe@duocuc.cl")
        @NotBlank(message = "El usuario es obligatorio")
        String usuario) {
}
