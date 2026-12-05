package com.electra.protocolos.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.electra.protocolos.Datos;
import com.electra.protocolos.exception.Conflicto;
import com.electra.protocolos.exception.ManejadorErrores;
import com.electra.protocolos.exception.NoEncontrado;
import com.electra.protocolos.exception.Prohibido;
import com.electra.protocolos.model.EstadoProtocolo;
import com.electra.protocolos.model.Protocolo;
import com.electra.protocolos.service.ProtocoloService;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/** Pruebas de los endpoints REST de /api/protocolos con el servicio simulado (sin servidor ni BD). */
class ProtocoloControllerTest {

    private final ProtocoloService servicio = mock(ProtocoloService.class);
    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new ProtocoloController(servicio))
            .setControllerAdvice(new ManejadorErrores())
            .build();

    private ResultActions enviarPost(String json) throws Exception {
        return mvc.perform(post("/api/protocolos").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions enviarPut(String ruta, String json) throws Exception {
        return mvc.perform(put(ruta).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    @DisplayName("POST crea el protocolo y responde 201 con su número")
    void crear() throws Exception {
        when(servicio.crear(any())).thenReturn(Datos.protocolo());

        enviarPost("""
                {"equipo":"TR-001","fecha":"21/11/2026","responsable":"Camila Rojas","creadoPor":"camila@duocuc.cl"}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.numero").value("#000123"))
                .andExpect(jsonPath("$.estado").value("Registrado en terreno"));
    }

    @Test
    @DisplayName("POST con datos inválidos responde 400 por campo")
    void crearInvalido() throws Exception {
        enviarPost("""
                {"equipo":"","fecha":"mañana","responsable":"A","creadoPor":""}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.equipo").value("El equipo es obligatorio"))
                .andExpect(jsonPath("$.campos.fecha").value("La fecha debe tener el formato dd/MM/aaaa"))
                .andExpect(jsonPath("$.campos.responsable").value("El responsable debe tener entre 3 y 100 caracteres"))
                .andExpect(jsonPath("$.campos.creadoPor").value("El creador es obligatorio"));

        verify(servicio, never()).crear(any());
    }

    @Test
    @DisplayName("GET lista los protocolos y el siguiente número")
    void listarYSiguienteNumero() throws Exception {
        when(servicio.listar("camila")).thenReturn(List.of(Datos.protocolo()));
        when(servicio.siguienteNumero()).thenReturn("#000124");

        mvc.perform(get("/api/protocolos").param("usuario", "camila"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].numero").value("#000123"));
        mvc.perform(get("/api/protocolos/siguiente-numero"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numero").value("#000124"));
    }

    @Test
    @DisplayName("GET de un protocolo acepta el número codificado y responde 404 si no existe")
    void obtenerProtocolo() throws Exception {
        when(servicio.buscar("#000123", "camila")).thenReturn(Datos.protocolo());
        when(servicio.buscar("999", "camila")).thenThrow(new NoEncontrado("No existe el protocolo #000999"));

        // Como variable de la URL, "#" viaja codificado como %23 (igual que lo hace Retrofit con @Path).
        mvc.perform(get("/api/protocolos/{numero}", "#000123").param("usuario", "camila"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.equipo").value("TR-001"));
        mvc.perform(get("/api/protocolos/999").param("usuario", "camila"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET pruebas del protocolo")
    void pruebasDelProtocolo() throws Exception {
        when(servicio.pruebasDelProtocolo("123", "camila")).thenReturn(List.of(Datos.PRUEBA));

        mvc.perform(get("/api/protocolos/123/pruebas").param("usuario", "camila"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].unidad").value("MΩ"));
    }

    @Test
    @DisplayName("PUT estado formaliza y responde 403 o 409 según la regla")
    void cambiarEstado() throws Exception {
        Protocolo formalizado = Datos.protocolo(123, Datos.TECNICO.usuario(), EstadoProtocolo.FORMALIZADO);
        when(servicio.cambiarEstado("123", "Formalizado", "jefe")).thenReturn(formalizado);
        when(servicio.cambiarEstado("123", "Formalizado", "camila"))
                .thenThrow(new Prohibido("El rol tecnico no puede formalizar protocolos"));
        when(servicio.cambiarEstado("8", "Formalizado", "jefe")).thenThrow(new Conflicto("ya está formalizado"));

        enviarPut("/api/protocolos/123/estado", """
                {"estado":"Formalizado","usuario":"jefe"}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Formalizado"));
        enviarPut("/api/protocolos/123/estado", """
                {"estado":"Formalizado","usuario":"camila"}""")
                .andExpect(status().isForbidden());
        enviarPut("/api/protocolos/8/estado", """
                {"estado":"Formalizado","usuario":"jefe"}""")
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("PUT estado con un estado inexistente responde 400")
    void estadoInexistente() throws Exception {
        enviarPut("/api/protocolos/123/estado", """
                {"estado":"Aprobado","usuario":"jefe"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.estado").exists());
    }

    @Test
    @DisplayName("PUT observaciones devuelve el protocolo actualizado")
    void actualizarObservaciones() throws Exception {
        Protocolo actualizado = Datos.protocolo();
        actualizado.setObservaciones("Nueva");
        when(servicio.actualizarObservaciones("123", "Nueva", "camila")).thenReturn(actualizado);

        enviarPut("/api/protocolos/123/observaciones", """
                {"observaciones":"Nueva","usuario":"camila"}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.observaciones").value("Nueva"));
    }

    @Test
    @DisplayName("DELETE responde 204 y sin el usuario 400")
    void eliminar() throws Exception {
        mvc.perform(delete("/api/protocolos/123").param("usuario", "camila"))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/api/protocolos/123"))
                .andExpect(status().isBadRequest());

        verify(servicio).eliminar("123", "camila");
    }

    @Test
    @DisplayName("un cuerpo que no es JSON responde 400")
    void cuerpoNoJson() throws Exception {
        enviarPost("{").andExpect(status().isBadRequest());
    }
}
