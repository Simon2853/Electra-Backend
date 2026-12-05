package com.electra.pruebas.dto;

import com.electra.pruebas.model.Prueba;
import io.swagger.v3.oas.annotations.media.Schema;

public record PruebaResponse(
        long id,
        String equipo,
        String tipoPrueba,
        String fecha,
        String hora,
        String medicion,
        String unidad,
        String resultado,
        String observaciones,
        String fotoUrl,
        Double latitud,
        Double longitud,
        String creadoPor,
        @Schema(description = "Momento del registro en epoch milisegundos")
        long creadoEn) {

    public static PruebaResponse de(Prueba p) {
        return new PruebaResponse(
                p.getId() == null ? 0 : p.getId(),
                p.getEquipo(),
                p.getTipoPrueba(),
                p.getFecha(),
                p.getHora(),
                p.getMedicion(),
                p.getUnidad(),
                p.getResultado(),
                p.getObservaciones(),
                p.getFotoUrl(),
                p.getLatitud(),
                p.getLongitud(),
                p.getCreadoPor(),
                p.getCreadoEn());
    }
}
