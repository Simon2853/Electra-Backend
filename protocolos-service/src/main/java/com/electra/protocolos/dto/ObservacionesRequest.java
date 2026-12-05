package com.electra.protocolos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ObservacionesRequest(
        @NotNull(message = "Las observaciones son obligatorias (pueden ir vacías)")
        @Size(max = 1000, message = "Las observaciones admiten hasta 1000 caracteres")
        String observaciones,

        @NotBlank(message = "El usuario es obligatorio")
        String usuario) {
}
