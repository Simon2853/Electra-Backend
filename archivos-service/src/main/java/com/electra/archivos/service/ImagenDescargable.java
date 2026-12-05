package com.electra.archivos.service;

import com.electra.archivos.model.Archivo;

/** Imagen lista para enviarse: sus datos y sus bytes. */
public record ImagenDescargable(Archivo archivo, byte[] bytes) {
}
