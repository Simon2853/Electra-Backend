package com.electra.protocolos.client;

/** Una prueba tal como la entrega pruebas-service (solo los campos que muestra un protocolo). */
public record PruebaRemota(
        long id,
        String equipo,
        String tipoPrueba,
        String fecha,
        String hora,
        String medicion,
        String unidad,
        String resultado) {
}
