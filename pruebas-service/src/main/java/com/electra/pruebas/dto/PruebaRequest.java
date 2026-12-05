package com.electra.pruebas.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Datos que envía la app al registrar una prueba. id y creadoEn los asigna el servidor. */
public record PruebaRequest(
        @Schema(example = "TR-001")
        @NotBlank(message = "El equipo es obligatorio")
        @Size(max = 20, message = "El código de equipo admite hasta 20 caracteres")
        String equipo,

        @Schema(example = "Resistencia de aislamiento")
        @NotBlank(message = "El tipo de prueba es obligatorio")
        @Size(max = 80, message = "El tipo de prueba admite hasta 80 caracteres")
        String tipoPrueba,

        @Schema(example = "21/11/2026")
        @NotNull(message = "La fecha debe tener el formato dd/MM/aaaa")
        @Pattern(regexp = "\\d{2}/\\d{2}/\\d{4}", message = "La fecha debe tener el formato dd/MM/aaaa")
        String fecha,

        @Schema(example = "14:30")
        @NotNull(message = "La hora debe tener el formato HH:mm")
        @Pattern(regexp = "([01]\\d|2[0-3]):[0-5]\\d", message = "La hora debe tener el formato HH:mm")
        String hora,

        @Schema(example = "125.5")
        @NotNull(message = "La medición debe ser un número (ej: 125.5)")
        @Pattern(regexp = "-?\\d+(\\.\\d+)?", message = "La medición debe ser un número (ej: 125.5)")
        String medicion,

        @Schema(example = "MΩ")
        @NotBlank(message = "La unidad es obligatoria")
        @Size(max = 10, message = "La unidad admite hasta 10 caracteres")
        String unidad,

        @Schema(example = "Aprobado")
        @NotNull(message = "El resultado debe ser Aprobado o Rechazado")
        @Pattern(regexp = "Aprobado|Rechazado", message = "El resultado debe ser Aprobado o Rechazado")
        String resultado,

        @Size(max = 1000, message = "Las observaciones admiten hasta 1000 caracteres")
        String observaciones,

        @Schema(description = "URL de la foto entregada por archivos-service")
        @Size(max = 500, message = "La URL de la foto admite hasta 500 caracteres")
        String fotoUrl,

        @DecimalMin(value = "-90.0", message = "La latitud debe estar entre -90 y 90")
        @DecimalMax(value = "90.0", message = "La latitud debe estar entre -90 y 90")
        Double latitud,

        @DecimalMin(value = "-180.0", message = "La longitud debe estar entre -180 y 180")
        @DecimalMax(value = "180.0", message = "La longitud debe estar entre -180 y 180")
        Double longitud,

        @Schema(description = "Login de quien registra; se comprueba en usuarios-service", example = "camila@duocuc.cl")
        @NotBlank(message = "El creador es obligatorio")
        String creadoPor) {
}
