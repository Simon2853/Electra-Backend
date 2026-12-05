package com.electra.archivos.controller;

import com.electra.archivos.dto.ArchivoResponse;
import com.electra.archivos.service.ArchivoService;
import com.electra.archivos.service.ImagenDescargable;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "Archivos")
@RestController
@RequestMapping("/api/archivos")
public class ArchivoController {

    private final ArchivoService servicio;

    public ArchivoController(ArchivoService servicio) {
        this.servicio = servicio;
    }

    @Operation(summary = "Subir una imagen", description = "multipart/form-data con la parte \"archivo\". Máximo 5 MB.")
    @ApiResponse(responseCode = "201", description = "Imagen guardada; la respuesta trae su ruta")
    @ApiResponse(responseCode = "400", description = "Imagen vacía, categoría desconocida o falta el usuario")
    @ApiResponse(responseCode = "413", description = "Supera los 5 MB")
    @ApiResponse(responseCode = "415", description = "No es JPEG, PNG ni WebP")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ArchivoResponse subir(
            @RequestPart("archivo") MultipartFile archivo,
            @Parameter(description = "evidencia o perfil", example = "evidencia") @RequestParam String categoria,
            @Parameter(description = "Login de quien sube", example = "camila@duocuc.cl") @RequestParam String subidoPor)
            throws IOException {
        return ArchivoResponse.de(servicio.subir(archivo.getBytes(), archivo.getOriginalFilename(), categoria, subidoPor));
    }

    @Operation(summary = "Descargar la imagen", description = "Es la ruta que usa la app con Coil (AsyncImage).")
    @ApiResponse(responseCode = "404", description = "No existe")
    @GetMapping("/{id}")
    public ResponseEntity<byte[]> descargar(@PathVariable String id) {
        ImagenDescargable imagen = servicio.descargar(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(imagen.archivo().getTipoContenido()))
                // Una imagen nunca cambia (otra foto = otro id): el teléfono puede guardarla en caché.
                .cacheControl(CacheControl.maxAge(30, TimeUnit.DAYS).cachePublic())
                .body(imagen.bytes());
    }

    @Operation(summary = "Datos de una imagen (sin descargarla)")
    @GetMapping("/{id}/info")
    public ArchivoResponse info(@PathVariable String id) {
        return ArchivoResponse.de(servicio.info(id));
    }

    @Operation(summary = "Imágenes subidas por un usuario, de la más reciente a la más antigua")
    @GetMapping
    public List<ArchivoResponse> listar(@RequestParam String subidoPor) {
        return servicio.listar(subidoPor).stream().map(ArchivoResponse::de).toList();
    }

    @Operation(summary = "Eliminar una imagen", description = "Solo quien la subió.")
    @ApiResponse(responseCode = "204", description = "Eliminada")
    @ApiResponse(responseCode = "403", description = "No la subió este usuario")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable String id, @RequestParam String usuario) {
        servicio.eliminar(id, usuario);
    }
}
