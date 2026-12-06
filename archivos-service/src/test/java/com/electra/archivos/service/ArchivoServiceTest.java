package com.electra.archivos.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.electra.archivos.Datos;
import com.electra.archivos.exception.NoEncontrado;
import com.electra.archivos.exception.Prohibido;
import com.electra.archivos.exception.SolicitudInvalida;
import com.electra.archivos.exception.TipoNoSoportado;
import com.electra.archivos.model.Archivo;
import com.electra.archivos.model.Categoria;
import com.electra.archivos.repository.ArchivoRepository;
import com.electra.archivos.storage.Almacenamiento;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

/** Pruebas de las reglas de ArchivoService; repositorio y almacenamiento son mocks. */
class ArchivoServiceTest {

    private final ArchivoRepository repositorio = mock(ArchivoRepository.class);
    private final Almacenamiento almacenamiento = mock(Almacenamiento.class);
    private ArchivoService servicio;

    @BeforeEach
    void preparar() {
        servicio = new ArchivoService(repositorio, almacenamiento, () -> 7_000L, () -> "id-fijo");
        when(repositorio.save(any(Archivo.class))).thenAnswer(llamada -> llamada.getArgument(0));
    }

    // ---------- subir ----------

    @Test
    @DisplayName("subir guarda la imagen en disco con la extensión de su formato real")
    void subirUsaFormatoReal() {
        Archivo archivo = servicio.subir(Datos.PNG, "captura.jpg", "Evidencia", " camila@duocuc.cl ");

        verify(almacenamiento).guardar("id-fijo.png", Datos.PNG);
        assertEquals("id-fijo", archivo.getId());
        assertEquals("image/png", archivo.getTipoContenido()); // manda el contenido, no el nombre .jpg
        assertEquals("captura.jpg", archivo.getNombreOriginal());
        assertEquals(Categoria.EVIDENCIA, archivo.getCategoria());
        assertEquals("camila@duocuc.cl", archivo.getSubidoPor());
        assertEquals(Datos.PNG.length, archivo.getTamano());
        assertEquals(7_000L, archivo.getSubidoEn());
    }

    @Test
    @DisplayName("sin nombre original se usa el nombre en disco")
    void sinNombreOriginal() {
        assertEquals("id-fijo.jpg", servicio.subir(Datos.JPEG, null, "perfil", "camila").getNombreOriginal());
        assertEquals("id-fijo.webp", servicio.subir(Datos.WEBP, " ", "perfil", "camila").getNombreOriginal());
    }

    @Test
    @DisplayName("subir rechaza archivos vacíos, categorías desconocidas y usuario vacío")
    void subirRechazaDatosInvalidos() {
        assertThrows(SolicitudInvalida.class, () -> servicio.subir(new byte[0], "a.jpg", "evidencia", "camila"));
        assertThrows(SolicitudInvalida.class, () -> servicio.subir(Datos.JPEG, "a.jpg", "documento", "camila"));
        assertThrows(SolicitudInvalida.class, () -> servicio.subir(Datos.JPEG, "a.jpg", "evidencia", " "));
        verify(almacenamiento, never()).guardar(anyString(), any());
    }

    @Test
    @DisplayName("subir rechaza lo que no es imagen aunque se llame foto.jpg")
    void subirRechazaNoImagen() {
        assertThrows(TipoNoSoportado.class, () -> servicio.subir(Datos.TEXTO, "foto.jpg", "evidencia", "camila"));
        verify(almacenamiento, never()).guardar(anyString(), any());
    }

    @Test
    @DisplayName("si la BD falla se borra la imagen del disco para no dejarla huérfana")
    void bdFallaBorraImagen() {
        when(repositorio.save(any(Archivo.class))).thenThrow(new IllegalStateException("BD caída"));

        assertThrows(IllegalStateException.class, () -> servicio.subir(Datos.JPEG, "a.jpg", "evidencia", "camila"));
        InOrder orden = inOrder(almacenamiento);
        orden.verify(almacenamiento).guardar("id-fijo.jpg", Datos.JPEG);
        orden.verify(almacenamiento).eliminar("id-fijo.jpg");
    }

    // ---------- consultar ----------

    @Test
    @DisplayName("descargar entrega los datos y los bytes")
    void descargar() {
        when(repositorio.findById("abc")).thenReturn(Optional.of(Datos.archivo()));
        when(almacenamiento.leer("abc.jpg")).thenReturn(Optional.of(Datos.JPEG));

        ImagenDescargable imagen = servicio.descargar("abc");

        assertEquals("image/jpeg", imagen.archivo().getTipoContenido());
        assertArrayEquals(Datos.JPEG, imagen.bytes());
    }

    @Test
    @DisplayName("descargar responde 404 si no existe el registro o falta la imagen en disco")
    void descargarInexistente() {
        when(repositorio.findById("nada")).thenReturn(Optional.empty());
        when(repositorio.findById("abc")).thenReturn(Optional.of(Datos.archivo()));
        when(almacenamiento.leer("abc.jpg")).thenReturn(Optional.empty());

        assertThrows(NoEncontrado.class, () -> servicio.descargar("nada"));
        assertThrows(NoEncontrado.class, () -> servicio.descargar("abc"));
    }

    @Test
    @DisplayName("listar busca por quien subió, sin espacios")
    void listarSinEspacios() {
        when(repositorio.findAllBySubidoPorOrderBySubidoEnDesc("camila")).thenReturn(List.of(Datos.archivo()));

        assertEquals(1, servicio.listar(" camila ").size());
    }

    // ---------- eliminar ----------

    @Test
    @DisplayName("quien subió la imagen la elimina de la BD y del disco")
    void eliminarPropia() {
        Archivo archivo = Datos.archivo();
        when(repositorio.findById("abc")).thenReturn(Optional.of(archivo));

        servicio.eliminar("abc", "camila@duocuc.cl");

        verify(repositorio).delete(archivo);
        verify(almacenamiento).eliminar("abc.jpg");
    }

    @Test
    @DisplayName("nadie más puede eliminar una imagen ajena")
    void eliminarAjena() {
        when(repositorio.findById("abc")).thenReturn(Optional.of(Datos.archivo()));

        assertThrows(Prohibido.class, () -> servicio.eliminar("abc", "otro"));
        verify(repositorio, never()).delete(any(Archivo.class));
    }

    @Test
    @DisplayName("renombrar usuario mantiene sus fotos asociadas al login nuevo")
    void renombrarUsuario() {
        when(repositorio.renombrarAutor("tec@demo.cl", "nuevo@demo.cl")).thenReturn(2);

        assertEquals(2, servicio.renombrarUsuario("tec@demo.cl", " nuevo@demo.cl"));
    }
}
