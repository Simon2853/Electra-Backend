package com.electra.pruebas.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.electra.pruebas.Datos;
import com.electra.pruebas.exception.NoEncontrado;
import com.electra.pruebas.exception.ServicioNoDisponible;
import com.electra.pruebas.model.Alcance;
import feign.FeignException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas de la comunicación con usuarios-service: el cliente Feign se simula con Mockito. */
class ServicioUsuariosTest {

    private final UsuariosClient cliente = mock(UsuariosClient.class);
    private final ServicioUsuarios servicio = new ServicioUsuarios(cliente);

    private static FeignException falla(int estado) {
        FeignException falla = mock(FeignException.class);
        when(falla.status()).thenReturn(estado);
        return falla;
    }

    @Test
    @DisplayName("obtener consulta el usuario sin espacios sobrantes")
    void obtenerSinEspacios() {
        when(cliente.obtener("camila@duocuc.cl")).thenReturn(Datos.TECNICO);

        assertEquals("tecnico", servicio.obtener("  camila@duocuc.cl ").rol());
    }

    @Test
    @DisplayName("un 404 de usuarios-service significa que el usuario no existe")
    void error404EsNoEncontrado() {
        FeignException noExiste = falla(404);
        when(cliente.obtener("nadie")).thenThrow(noExiste);

        assertThrows(NoEncontrado.class, () -> servicio.obtener("nadie"));
    }

    @Test
    @DisplayName("cualquier otra falla de usuarios-service responde servicio no disponible")
    void otraFallaEsServicioNoDisponible() {
        FeignException errorInterno = falla(500);
        FeignException sinConexion = falla(-1); // sin conexión: Feign no recibe código HTTP
        when(cliente.obtener("camila")).thenThrow(errorInterno);
        when(cliente.obtener("ana")).thenThrow(sinConexion);

        assertThrows(ServicioNoDisponible.class, () -> servicio.obtener("camila"));
        assertThrows(ServicioNoDisponible.class, () -> servicio.obtener("ana"));
    }

    @Test
    @DisplayName("alcanceDe arma el alcance según el rol y la creación de la cuenta")
    void alcanceSegunRol() {
        when(cliente.obtener("jefe@duocuc.cl")).thenReturn(Datos.SUPERVISOR);

        Alcance alcance = servicio.alcanceDe("jefe@duocuc.cl");

        assertTrue(alcance.veTodo());
        assertEquals(500, alcance.desde());
        assertEquals("jefe@duocuc.cl", alcance.usuario());
    }
}
