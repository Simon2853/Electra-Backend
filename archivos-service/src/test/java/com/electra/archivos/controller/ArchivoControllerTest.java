package com.electra.archivos.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.electra.archivos.Datos;
import com.electra.archivos.exception.ManejadorErrores;
import com.electra.archivos.exception.NoEncontrado;
import com.electra.archivos.exception.Prohibido;
import com.electra.archivos.exception.TipoNoSoportado;
import com.electra.archivos.service.ArchivoService;
import com.electra.archivos.service.ImagenDescargable;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

/** Pruebas de los endpoints REST de /api/archivos con el servicio simulado (sin servidor, BD ni disco). */
class ArchivoControllerTest {

    private final ArchivoService servicio = mock(ArchivoService.class);
    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new ArchivoController(servicio))
            .setControllerAdvice(new ManejadorErrores())
            .build();

    private final MockMultipartFile foto = new MockMultipartFile("archivo", "foto.jpg", "image/jpeg", Datos.JPEG);

    @Test
    @DisplayName("POST multipart sube la imagen y responde 201 con su ruta")
    void subir() throws Exception {
        when(servicio.subir(any(), eq("foto.jpg"), eq("evidencia"), eq("camila"))).thenReturn(Datos.archivo("abc"));

        mvc.perform(multipart("/api/archivos").file(foto).param("categoria", "evidencia").param("subidoPor", "camila"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ruta").value("/api/archivos/abc"))
                .andExpect(jsonPath("$.categoria").value("evidencia"));
    }

    @Test
    @DisplayName("POST sin la imagen o sin el usuario responde 400")
    void subirSinImagenOUsuario() throws Exception {
        mvc.perform(multipart("/api/archivos").param("categoria", "evidencia").param("subidoPor", "camila"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Falta la parte archivo con la imagen"));
        mvc.perform(multipart("/api/archivos").file(foto).param("categoria", "evidencia"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Falta el parámetro subidoPor"));
    }

    @Test
    @DisplayName("POST de algo que no es imagen responde 415 y si es muy grande 413")
    void subirNoImagenOMuyGrande() throws Exception {
        when(servicio.subir(any(), anyString(), anyString(), eq("camila")))
                .thenThrow(new TipoNoSoportado("Solo se aceptan imágenes JPEG, PNG o WebP"));
        when(servicio.subir(any(), anyString(), anyString(), eq("ana")))
                .thenThrow(new MaxUploadSizeExceededException(5_242_880));

        mvc.perform(multipart("/api/archivos").file(foto).param("categoria", "evidencia").param("subidoPor", "camila"))
                .andExpect(status().isUnsupportedMediaType());
        mvc.perform(multipart("/api/archivos").file(foto).param("categoria", "evidencia").param("subidoPor", "ana"))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.mensaje").value("La imagen supera el tamaño máximo de 5 MB"));
    }

    @Test
    @DisplayName("GET devuelve los bytes con su tipo de contenido y caché")
    void descargar() throws Exception {
        when(servicio.descargar("abc")).thenReturn(new ImagenDescargable(Datos.archivo(), Datos.JPEG));

        mvc.perform(get("/api/archivos/abc"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/jpeg"))
                .andExpect(content().bytes(Datos.JPEG))
                .andExpect(header().string("Cache-Control", "max-age=2592000, public"));
    }

    @Test
    @DisplayName("GET de una imagen inexistente responde 404")
    void descargarInexistente() throws Exception {
        when(servicio.descargar("nada")).thenThrow(new NoEncontrado("No existe el archivo nada"));

        mvc.perform(get("/api/archivos/nada")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET info y listado devuelven los datos")
    void infoYListado() throws Exception {
        when(servicio.info("abc")).thenReturn(Datos.archivo());
        when(servicio.listar("camila@duocuc.cl")).thenReturn(List.of(Datos.archivo(), Datos.archivo("def")));

        mvc.perform(get("/api/archivos/abc/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombreOriginal").value("foto.jpg"));
        mvc.perform(get("/api/archivos").param("subidoPor", "camila@duocuc.cl"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    @DisplayName("DELETE responde 204 o 403 si la imagen es ajena")
    void eliminar() throws Exception {
        doThrow(new Prohibido("Solo quien subió la imagen puede eliminarla")).when(servicio).eliminar("abc", "otro");

        mvc.perform(delete("/api/archivos/abc").param("usuario", "camila")).andExpect(status().isNoContent());
        mvc.perform(delete("/api/archivos/abc").param("usuario", "otro")).andExpect(status().isForbidden());
        verify(servicio).eliminar("abc", "camila");
    }
}
