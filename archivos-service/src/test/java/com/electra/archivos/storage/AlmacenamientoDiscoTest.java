package com.electra.archivos.storage;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electra.archivos.Datos;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Pruebas del guardado en disco, en una carpeta temporal que JUnit crea y borra en cada prueba. */
class AlmacenamientoDiscoTest {

    @TempDir
    Path carpeta;

    @Test
    @DisplayName("crea la carpeta si no existe")
    void creaLaCarpeta() {
        Path nueva = carpeta.resolve("uploads");

        new AlmacenamientoDisco(nueva.toString());

        assertTrue(Files.isDirectory(nueva));
    }

    @Test
    @DisplayName("guarda, lee y elimina una imagen")
    void guardaLeeYElimina() {
        AlmacenamientoDisco disco = new AlmacenamientoDisco(carpeta.toString());

        disco.guardar("a.jpg", Datos.JPEG);
        assertArrayEquals(Datos.JPEG, disco.leer("a.jpg").orElseThrow());

        disco.eliminar("a.jpg");
        assertFalse(Files.exists(carpeta.resolve("a.jpg")));
        assertTrue(disco.leer("a.jpg").isEmpty());
        assertDoesNotThrow(() -> disco.eliminar("a.jpg")); // eliminar algo que ya no está no falla
    }

    @Test
    @DisplayName("no permite salir de la carpeta")
    void noSaleDeLaCarpeta() {
        AlmacenamientoDisco disco = new AlmacenamientoDisco(carpeta.resolve("uploads").toString());

        assertThrows(IllegalArgumentException.class, () -> disco.guardar("../fuera.jpg", Datos.JPEG));
        assertThrows(IllegalArgumentException.class, () -> disco.leer("sub/carpeta.jpg"));
    }
}
