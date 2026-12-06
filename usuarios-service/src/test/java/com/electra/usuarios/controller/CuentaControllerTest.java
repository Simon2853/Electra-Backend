package com.electra.usuarios.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.electra.usuarios.exception.ManejadorErrores;
import com.electra.usuarios.exception.Prohibido;
import com.electra.usuarios.exception.ServicioNoDisponible;
import com.electra.usuarios.model.Rol;
import com.electra.usuarios.model.Usuario;
import com.electra.usuarios.service.GestionCuentas;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/** PUT /api/usuarios/{usuario}/cuenta con la gestión de cuentas simulada. */
class CuentaControllerTest {

    private final GestionCuentas cuentas = mock(GestionCuentas.class);
    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new CuentaController(cuentas))
            .setControllerAdvice(new ManejadorErrores())
            .build();

    private ResultActions enviar(String json) throws Exception {
        return mvc.perform(put("/api/usuarios/tec@demo.cl/cuenta").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    @DisplayName("responde la cuenta con el login nuevo")
    void actualiza() throws Exception {
        Usuario nueva = new Usuario("camila@demo.cl", "Camila Rojas", "hash", Rol.TECNICO);
        when(cuentas.actualizarCuenta("tec@demo.cl", "camila@demo.cl", "Camila Rojas", "Nueva#2026", "admin@demo.cl"))
                .thenReturn(nueva);

        enviar("""
                {"usuario":"camila@demo.cl","nombre":"Camila Rojas","contrasena":"Nueva#2026","solicitante":"admin@demo.cl"}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario").value("camila@demo.cl"))
                .andExpect(jsonPath("$.nombre").value("Camila Rojas"));
    }

    @Test
    @DisplayName("sin usuario, nombre o solicitante responde 400 sin llamar al servicio")
    void camposObligatorios() throws Exception {
        enviar("{\"usuario\":\"\",\"nombre\":\"\",\"solicitante\":\"\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.usuario").exists())
                .andExpect(jsonPath("$.campos.solicitante").exists());

        verify(cuentas, never()).actualizarCuenta(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("un usuario con @ que no es un correo válido responde 400 sin llamar al servicio")
    void correoInvalido() throws Exception {
        for (String usuario : new String[] {"tec@demo", "tec@@demo.cl", "@demo.cl", "con espacio"}) {
            enviar("{\"usuario\":\"" + usuario + "\",\"nombre\":\"Camila\",\"solicitante\":\"admin@demo.cl\"}")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.campos.usuario").exists());
        }
        verify(cuentas, never()).actualizarCuenta(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("traduce los errores del servicio a 403 y 503")
    void errores() throws Exception {
        String cuerpo = "{\"usuario\":\"c@demo.cl\",\"nombre\":\"Camila\",\"solicitante\":\"sup@demo.cl\"}";
        when(cuentas.actualizarCuenta(any(), any(), any(), any(), any())).thenThrow(new Prohibido("no"));
        enviar(cuerpo).andExpect(status().isForbidden());

        doThrow(new ServicioNoDisponible("caído")).when(cuentas).actualizarCuenta(any(), any(), any(), any(), any());
        enviar(cuerpo).andExpect(status().isServiceUnavailable());
    }
}
