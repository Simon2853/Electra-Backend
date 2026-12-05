package com.electra.archivos.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electra.archivos.Datos;
import com.electra.archivos.dto.ArchivoResponse;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas de la detección del formato por el contenido real del archivo. */
class FormatoImagenTest {

    @Test
    @DisplayName("reconoce JPEG, PNG y WebP por sus primeros bytes")
    void reconoceFormatos() {
        assertEquals(Optional.of(FormatoImagen.JPEG), FormatoImagen.detectar(Datos.JPEG));
        assertEquals(Optional.of(FormatoImagen.PNG), FormatoImagen.detectar(Datos.PNG));
        assertEquals(Optional.of(FormatoImagen.WEBP), FormatoImagen.detectar(Datos.WEBP));
    }

    @Test
    @DisplayName("rechaza lo que no es imagen aunque sea muy corto")
    void rechazaLoQueNoEsImagen() {
        assertTrue(FormatoImagen.detectar(Datos.TEXTO).isEmpty());
        assertTrue(FormatoImagen.detectar(new byte[] {(byte) 0xFF}).isEmpty());
        assertTrue(FormatoImagen.detectar("RIFF0000WAVE".getBytes(StandardCharsets.US_ASCII)).isEmpty()); // RIFF de audio, no WebP
    }

    @Test
    @DisplayName("la respuesta entrega la ruta relativa y la categoría en minúsculas")
    void respuestaConRutaRelativa() {
        ArchivoResponse respuesta = ArchivoResponse.de(Datos.archivo("123"));

        assertEquals("/api/archivos/123", respuesta.ruta());
        assertEquals("evidencia", respuesta.categoria());
        assertEquals("image/jpeg", respuesta.tipoContenido());
    }
}
