package com.electra.archivos.dto;

import com.electra.archivos.model.Archivo;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Locale;

/** Datos de un archivo subido. */
public record ArchivoResponse(
        String id,

        @Schema(
                description = "Ruta relativa para descargar la imagen a través del Gateway. La app le antepone su URL base, "
                        + "así la ruta guardada en otros servicios sigue sirviendo aunque cambie la URL pública.",
                example = "/api/archivos/3f2a9c1e-8b7d-4c6a-9e21-5d4f8a7b6c30")
        String ruta,

        String nombreOriginal,
        @Schema(example = "image/jpeg")
        String tipoContenido,
        @Schema(description = "Tamaño en bytes")
        long tamano,
        @Schema(example = "evidencia")
        String categoria,
        String subidoPor,
        long subidoEn) {

    public static ArchivoResponse de(Archivo a) {
        return new ArchivoResponse(
                a.getId(),
                "/api/archivos/" + a.getId(),
                a.getNombreOriginal(),
                a.getTipoContenido(),
                a.getTamano(),
                a.getCategoria().name().toLowerCase(Locale.ROOT),
                a.getSubidoPor(),
                a.getSubidoEn());
    }
}
