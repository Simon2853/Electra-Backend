package com.electra.protocolos.controller;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.electra.protocolos.exception.ManejadorErrores;
import com.electra.protocolos.service.ProtocoloService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/** Endpoint interno que usa usuarios-service cuando un administrador cambia el login de una cuenta. */
class InternoControllerTest {

    private final ProtocoloService servicio = mock(ProtocoloService.class);
    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new InternoController(servicio))
            .setControllerAdvice(new ManejadorErrores())
            .build();

    @Test
    @DisplayName("PUT cambia el login en los registros y responde cuántos cambiaron")
    void renombra() throws Exception {
        when(servicio.renombrarUsuario("tec@demo.cl", "nuevo@demo.cl")).thenReturn(3);

        mvc.perform(put("/interno/usuarios/tec@demo.cl").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nuevo\":\"nuevo@demo.cl\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.actualizados").value(3));
    }

    @Test
    @DisplayName("sin el login nuevo responde 400 y no cambia nada")
    void sinNuevo() throws Exception {
        mvc.perform(put("/interno/usuarios/tec@demo.cl").contentType(MediaType.APPLICATION_JSON).content("{\"nuevo\":\" \"}"))
                .andExpect(status().isBadRequest());

        verify(servicio, never()).renombrarUsuario(anyString(), anyString());
    }
}
