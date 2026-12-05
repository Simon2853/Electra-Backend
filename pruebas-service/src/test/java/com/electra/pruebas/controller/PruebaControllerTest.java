package com.electra.pruebas.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.electra.pruebas.Datos;
import com.electra.pruebas.exception.ManejadorErrores;
import com.electra.pruebas.exception.NoEncontrado;
import com.electra.pruebas.exception.Prohibido;
import com.electra.pruebas.exception.ServicioNoDisponible;
import com.electra.pruebas.service.PruebaService;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/** Pruebas de los endpoints REST de /api/pruebas con el servicio simulado (sin servidor ni BD). */
class PruebaControllerTest {

    private static final String CUERPO_VALIDO = """
            {"equipo":"TR-001","tipoPrueba":"Resistencia de aislamiento","fecha":"21/11/2026","hora":"14:30",
             "medicion":"125.5","unidad":"MΩ","resultado":"Aprobado","creadoPor":"camila@duocuc.cl"}""";

    private final PruebaService servicio = mock(PruebaService.class);
    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new PruebaController(servicio))
            .setControllerAdvice(new ManejadorErrores())
            .build();

    private ResultActions registrar(String cuerpo) throws Exception {
        return mvc.perform(post("/api/pruebas").contentType(MediaType.APPLICATION_JSON).content(cuerpo));
    }

    @Test
    @DisplayName("POST registra la prueba y responde 201")
    void registrarCreada() throws Exception {
        when(servicio.registrar(any())).thenReturn(Datos.prueba(5, "camila@duocuc.cl"));

        registrar(CUERPO_VALIDO)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.creadoPor").value("camila@duocuc.cl"));
    }

    @Test
    @DisplayName("POST con formato inválido responde 400 con el error de cada campo")
    void registrarFormatoInvalido() throws Exception {
        registrar("""
                {"equipo":"","tipoPrueba":"X","fecha":"2026-11-21","hora":"25:00","medicion":"abc",
                 "unidad":"V","resultado":"Quizás","latitud":120,"creadoPor":"camila"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.equipo").value("El equipo es obligatorio"))
                .andExpect(jsonPath("$.campos.fecha").value("La fecha debe tener el formato dd/MM/aaaa"))
                .andExpect(jsonPath("$.campos.hora").value("La hora debe tener el formato HH:mm"))
                .andExpect(jsonPath("$.campos.medicion").value("La medición debe ser un número (ej: 125.5)"))
                .andExpect(jsonPath("$.campos.resultado").value("El resultado debe ser Aprobado o Rechazado"))
                .andExpect(jsonPath("$.campos.latitud").value("La latitud debe estar entre -90 y 90"));

        verify(servicio, never()).registrar(any());
    }

    @Test
    @DisplayName("POST responde 403 si el rol no puede registrar y 503 si usuarios-service está caído")
    void registrarProhibidoYServicioCaido() throws Exception {
        when(servicio.registrar(any()))
                .thenThrow(new Prohibido("El rol supervisor no registra pruebas"))
                .thenThrow(new ServicioNoDisponible("usuarios-service no está disponible"));

        registrar(CUERPO_VALIDO).andExpect(status().isForbidden());
        registrar(CUERPO_VALIDO)
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.mensaje").value("usuarios-service no está disponible"));
    }

    @Test
    @DisplayName("POST con un cuerpo que no es JSON responde 400")
    void registrarCuerpoNoJson() throws Exception {
        registrar("{").andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GET lista las pruebas del usuario y filtra por equipo")
    void listarConFiltro() throws Exception {
        when(servicio.listar("camila", "TR-001")).thenReturn(List.of(Datos.prueba(), Datos.prueba(2, "camila")));

        mvc.perform(get("/api/pruebas").param("usuario", "camila").param("equipo", "TR-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    @DisplayName("GET sin el parámetro usuario responde 400")
    void listarSinUsuario() throws Exception {
        mvc.perform(get("/api/pruebas"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Falta el parámetro usuario"));
    }

    @Test
    @DisplayName("GET equipos devuelve los códigos con registros")
    void equipos() throws Exception {
        when(servicio.equiposConRegistros("camila")).thenReturn(List.of("TR-001"));

        mvc.perform(get("/api/pruebas/equipos").param("usuario", "camila"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value("TR-001"));
    }

    @Test
    @DisplayName("GET por id devuelve la prueba o 404")
    void obtenerPorId() throws Exception {
        when(servicio.buscar(1, "camila")).thenReturn(Datos.prueba());
        when(servicio.buscar(99, "camila")).thenThrow(new NoEncontrado("No existe la prueba 99"));

        mvc.perform(get("/api/pruebas/1").param("usuario", "camila"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.medicion").value("125.5"));
        mvc.perform(get("/api/pruebas/99").param("usuario", "camila"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("DELETE responde 204")
    void eliminar() throws Exception {
        mvc.perform(delete("/api/pruebas/1").param("usuario", "camila"))
                .andExpect(status().isNoContent());

        verify(servicio).eliminar(1, "camila");
    }
}
