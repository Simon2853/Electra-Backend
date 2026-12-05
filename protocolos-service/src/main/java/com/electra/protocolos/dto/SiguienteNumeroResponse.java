package com.electra.protocolos.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record SiguienteNumeroResponse(
        @Schema(description = "Número que tendría el próximo protocolo (referencial: se confirma al guardar)", example = "#000124")
        String numero) {
}
