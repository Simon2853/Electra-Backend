package com.electra.protocolos.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.electra.protocolos.Datos;
import com.electra.protocolos.exception.NoEncontrado;
import com.electra.protocolos.exception.ServicioNoDisponible;
import com.electra.protocolos.model.Alcance;
import feign.FeignException;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas de la comunicación con usuarios-service y pruebas-service (clientes Feign simulados). */
class ServiciosRemotosTest {

    private final UsuariosClient usuarios = mock(UsuariosClient.class);
    private final PruebasClient pruebas = mock(PruebasClient.class);
    private final ServiciosRemotos remotos = new ServiciosRemotos(usuarios, pruebas);

    private static FeignException falla(int estado) {
        FeignException falla = mock(FeignException.class);
        when(falla.status()).thenReturn(estado);
        return falla;
    }

    @Test
    @DisplayName("usuario consulta sin espacios y alcanceDe usa rol y creación de la cuenta")
    void usuarioYAlcance() {
        when(usuarios.obtener("jefe@duocuc.cl")).thenReturn(Datos.SUPERVISOR);

        assertEquals("supervisor", remotos.usuario(" jefe@duocuc.cl ").rol());
        Alcance alcance = remotos.alcanceDe("jefe@duocuc.cl");
        assertTrue(alcance.veTodo());
        assertEquals(0, alcance.desde());
    }

    @Test
    @DisplayName("un 404 significa que no existe y otra falla que el servicio no está disponible")
    void traduceFallasDeUsuarios() {
        FeignException noExiste = falla(404);
        FeignException sinConexion = falla(-1);
        when(usuarios.obtener("nadie")).thenThrow(noExiste);
        when(usuarios.obtener("camila")).thenThrow(sinConexion);

        assertThrows(NoEncontrado.class, () -> remotos.usuario("nadie"));
        ServicioNoDisponible error = assertThrows(ServicioNoDisponible.class, () -> remotos.usuario("camila"));
        assertEquals("usuarios-service no está disponible; intente nuevamente", error.getMessage());
    }

    @Test
    @DisplayName("pruebasDe pide a pruebas-service las del equipo y traduce sus fallas")
    void pruebasDelEquipo() {
        FeignException caido = falla(503);
        when(pruebas.listar("camila", "TR-001")).thenReturn(List.of(Datos.PRUEBA));
        when(pruebas.listar("camila", "RL-004")).thenThrow(caido);

        assertEquals(1, remotos.pruebasDe(" camila ", "TR-001").size());
        ServicioNoDisponible error = assertThrows(ServicioNoDisponible.class, () -> remotos.pruebasDe("camila", "RL-004"));
        assertEquals("pruebas-service no está disponible; intente nuevamente", error.getMessage());
    }
}
