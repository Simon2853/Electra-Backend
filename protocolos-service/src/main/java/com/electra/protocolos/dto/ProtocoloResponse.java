package com.electra.protocolos.dto;

import com.electra.protocolos.model.Protocolo;
import io.swagger.v3.oas.annotations.media.Schema;

public record ProtocoloResponse(
        long id,
        @Schema(example = "#000123")
        String numero,
        String equipo,
        String fecha,
        String estado,
        String responsable,
        String observaciones,
        String creadoPor,
        long creadoEn,
        String formalizadoPor,
        Long formalizadoEn) {

    public static ProtocoloResponse de(Protocolo p) {
        return new ProtocoloResponse(
                p.getId() == null ? 0 : p.getId(),
                p.getNumero() == null ? "" : p.getNumero(),
                p.getEquipo(),
                p.getFecha(),
                p.getEstado(),
                p.getResponsable(),
                p.getObservaciones(),
                p.getCreadoPor(),
                p.getCreadoEn(),
                p.getFormalizadoPor(),
                p.getFormalizadoEn());
    }
}
