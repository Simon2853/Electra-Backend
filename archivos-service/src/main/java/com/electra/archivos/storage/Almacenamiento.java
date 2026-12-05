package com.electra.archivos.storage;

import java.util.Optional;

/**
 * Dónde se guardan los bytes de las imágenes. Es una interfaz para poder cambiar el disco local
 * por otro almacenamiento (p. ej. en la nube) sin tocar el servicio, y para simularlo en las pruebas.
 */
public interface Almacenamiento {

    void guardar(String nombre, byte[] bytes);

    /** Vacío si la imagen ya no está. */
    Optional<byte[]> leer(String nombre);

    void eliminar(String nombre);
}
