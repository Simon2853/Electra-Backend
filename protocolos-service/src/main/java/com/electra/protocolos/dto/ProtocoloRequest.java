package com.electra.protocolos.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Datos para crear un protocolo. El número y el estado inicial los asigna el servidor. */
public record ProtocoloRequest(
        @Schema(example = "TR-001")
        @NotBlank(message = "El equipo es obligatorio")
        @Size(max = 20, message = "El código de equipo admite hasta 20 caracteres")
        String equipo,

        @Schema(example = "21/11/2026")
        @NotNull(message = "La fecha debe tener el formato dd/MM/aaaa")
        @Pattern(regexp = "\\d{2}/\\d{2}/\\d{4}", message = "La fecha debe tener el formato dd/MM/aaaa")
        String fecha,

        @Schema(example = "Camila Rojas")
        @NotBlank(message = "El responsable es obligatorio")
        @Size(min = 3, max = 100, message = "El responsable debe tener entre 3 y 100 caracteres")
        String responsable,

        @Size(max = 1000, message = "Las observaciones admiten hasta 1000 caracteres")
        String observaciones,

        @Schema(description = "Login de quien crea; se comprueba en usuarios-service", example = "camila@duocuc.cl")
        @NotBlank(message = "El creador es obligatorio")
        String creadoPor) {
}
