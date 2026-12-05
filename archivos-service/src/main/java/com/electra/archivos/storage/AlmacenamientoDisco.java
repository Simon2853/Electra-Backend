package com.electra.archivos.storage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Guarda cada imagen como un archivo dentro de la carpeta configurada en archivos.directorio. */
@Component
public class AlmacenamientoDisco implements Almacenamiento {

    private final Path raiz;

    public AlmacenamientoDisco(@Value("${archivos.directorio}") String directorio) {
        this.raiz = Paths.get(directorio).toAbsolutePath().normalize();
        try {
            Files.createDirectories(raiz);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo crear la carpeta " + raiz, e);
        }
    }

    @Override
    public void guardar(String nombre, byte[] bytes) {
        try {
            Files.write(ruta(nombre), bytes);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public Optional<byte[]> leer(String nombre) {
        Path ruta = ruta(nombre);
        if (!Files.exists(ruta)) {
            return Optional.empty();
        }
        try {
            return Optional.of(Files.readAllBytes(ruta));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void eliminar(String nombre) {
        try {
            Files.deleteIfExists(ruta(nombre));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Impide salir de la carpeta con nombres como "../../secreto" (los nombres los genera el servidor igual). */
    private Path ruta(String nombre) {
        Path destino = raiz.resolve(nombre).normalize();
        if (!raiz.equals(destino.getParent())) {
            throw new IllegalArgumentException("Nombre de archivo inválido: " + nombre);
        }
        return destino;
    }
}
