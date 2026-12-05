package com.electra.archivos;

import com.electra.archivos.model.Archivo;
import com.electra.archivos.model.Categoria;
import java.nio.charset.StandardCharsets;

/** Datos de ejemplo: cabeceras mínimas de cada formato (basta con la "firma" de los primeros bytes). */
public final class Datos {

    public static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 1, 2, 3};
    public static final byte[] PNG = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0};
    public static final byte[] WEBP = "RIFF\0\0\0\0WEBPVP8 ".getBytes(StandardCharsets.US_ASCII);
    public static final byte[] TEXTO = "esto no es una imagen".getBytes(StandardCharsets.UTF_8);

    private Datos() {
    }

    public static Archivo archivo(String id, String subidoPor) {
        Archivo a = new Archivo();
        a.setId(id);
        a.setNombreOriginal("foto.jpg");
        a.setTipoContenido("image/jpeg");
        a.setTamano(JPEG.length);
        a.setCategoria(Categoria.EVIDENCIA);
        a.setSubidoPor(subidoPor);
        a.setSubidoEn(1_000);
        a.setNombreEnDisco(id + ".jpg");
        return a;
    }

    public static Archivo archivo(String id) {
        return archivo(id, "camila@duocuc.cl");
    }

    public static Archivo archivo() {
        return archivo("abc");
    }
}
