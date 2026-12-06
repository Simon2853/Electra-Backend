package com.electra.archivos.service;

import com.electra.archivos.exception.NoEncontrado;
import com.electra.archivos.exception.Prohibido;
import com.electra.archivos.exception.SolicitudInvalida;
import com.electra.archivos.exception.TipoNoSoportado;
import com.electra.archivos.model.Archivo;
import com.electra.archivos.model.Categoria;
import com.electra.archivos.model.FormatoImagen;
import com.electra.archivos.repository.ArchivoRepository;
import com.electra.archivos.storage.Almacenamiento;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reglas de los archivos: solo imágenes reales (JPEG, PNG o WebP), cada una con un id imposible
 * de adivinar, y solo quien subió una imagen puede eliminarla.
 */
@Service
@Transactional
public class ArchivoService {

    private final ArchivoRepository repositorio;
    private final Almacenamiento almacenamiento;
    private final LongSupplier reloj;
    private final Supplier<String> nuevoId;

    @Autowired
    public ArchivoService(ArchivoRepository repositorio, Almacenamiento almacenamiento) {
        this(repositorio, almacenamiento, System::currentTimeMillis, () -> UUID.randomUUID().toString());
    }

    /** Las pruebas entregan reloj e id fijos para poder comprobar el resultado. */
    public ArchivoService(ArchivoRepository repositorio, Almacenamiento almacenamiento, LongSupplier reloj,
            Supplier<String> nuevoId) {
        this.repositorio = repositorio;
        this.almacenamiento = almacenamiento;
        this.reloj = reloj;
        this.nuevoId = nuevoId;
    }

    public Archivo subir(byte[] bytes, String nombreOriginal, String categoria, String subidoPor) {
        if (bytes.length == 0) {
            throw new SolicitudInvalida("La imagen está vacía");
        }
        if (subidoPor.isBlank()) {
            throw new SolicitudInvalida("El usuario es obligatorio");
        }
        Categoria tipo = Arrays.stream(Categoria.values())
                .filter(c -> c.name().equalsIgnoreCase(categoria.trim()))
                .findFirst()
                .orElseThrow(() -> new SolicitudInvalida("Categoría desconocida: " + categoria + " (use evidencia o perfil)"));
        FormatoImagen formato = FormatoImagen.detectar(bytes)
                .orElseThrow(() -> new TipoNoSoportado("Solo se aceptan imágenes JPEG, PNG o WebP"));

        String id = nuevoId.get();
        String nombreEnDisco = id + "." + formato.extension();
        almacenamiento.guardar(nombreEnDisco, bytes);

        Archivo archivo = new Archivo();
        archivo.setId(id);
        archivo.setNombreOriginal(nombreOriginal == null || nombreOriginal.isBlank()
                ? nombreEnDisco
                : nombreOriginal.substring(0, Math.min(nombreOriginal.length(), 255)));
        archivo.setTipoContenido(formato.tipoContenido());
        archivo.setTamano(bytes.length);
        archivo.setCategoria(tipo);
        archivo.setSubidoPor(subidoPor.trim());
        archivo.setSubidoEn(reloj.getAsLong());
        archivo.setNombreEnDisco(nombreEnDisco);
        try {
            return repositorio.save(archivo);
        } catch (RuntimeException e) {
            almacenamiento.eliminar(nombreEnDisco); // sin datos en la BD, la imagen en disco quedaría huérfana
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public Archivo info(String id) {
        return repositorio.findById(id).orElseThrow(() -> new NoEncontrado("No existe el archivo " + id));
    }

    @Transactional(readOnly = true)
    public ImagenDescargable descargar(String id) {
        Archivo archivo = info(id);
        byte[] bytes = almacenamiento.leer(archivo.getNombreEnDisco())
                .orElseThrow(() -> new NoEncontrado("La imagen " + id + " ya no está disponible"));
        return new ImagenDescargable(archivo, bytes);
    }

    @Transactional(readOnly = true)
    public List<Archivo> listar(String subidoPor) {
        return repositorio.findAllBySubidoPorOrderBySubidoEnDesc(subidoPor.trim());
    }

    public void eliminar(String id, String usuario) {
        Archivo archivo = info(id);
        if (!archivo.getSubidoPor().equals(usuario.trim())) {
            throw new Prohibido("Solo quien subió la imagen puede eliminarla");
        }
        repositorio.delete(archivo);
        almacenamiento.eliminar(archivo.getNombreEnDisco());
    }

    /** Las fotos subidas por anterior pasan a nuevo, así puede seguir eliminándolas; devuelve cuántas cambiaron. */
    public int renombrarUsuario(String anterior, String nuevo) {
        return repositorio.renombrarAutor(anterior.trim(), nuevo.trim());
    }
}
