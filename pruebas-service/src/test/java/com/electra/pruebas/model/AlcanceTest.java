package com.electra.pruebas.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electra.pruebas.Datos;
import com.electra.pruebas.dto.PruebaResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas de la regla de visibilidad (qué pruebas ve cada rol) y de la conversión a JSON. */
class AlcanceTest {

    @Test
    @DisplayName("el técnico filtra por creador y no por fecha")
    void tecnicoFiltraPorCreador() {
        Alcance alcance = new Alcance("camila", false, 500);

        assertEquals("camila", alcance.creador());
        assertNull(alcance.creadosDesde());
        assertTrue(alcance.puedeVer(Datos.prueba(1, "camila", 1)));
        assertFalse(alcance.puedeVer(Datos.prueba(1, "otro")));
    }

    @Test
    @DisplayName("quien ve todo filtra solo por la fecha de creación de su cuenta")
    void quienVeTodoFiltraPorFecha() {
        Alcance alcance = new Alcance("jefe", true, 500);

        assertNull(alcance.creador());
        assertEquals(500L, alcance.creadosDesde());
        assertTrue(alcance.puedeVer(Datos.prueba(1, "otro", 500)));
        assertFalse(alcance.puedeVer(Datos.prueba(1, "otro", 499)));
    }

    @Test
    @DisplayName("la respuesta copia todos los campos de la entidad")
    void respuestaCopiaCampos() {
        Prueba prueba = Datos.prueba(9, Datos.TECNICO.usuario(), 42);
        prueba.setFotoUrl("http://foto");
        prueba.setLatitud(1.0);
        prueba.setLongitud(2.0);

        PruebaResponse respuesta = PruebaResponse.de(prueba);

        assertEquals(9, respuesta.id());
        assertEquals("TR-001", respuesta.equipo());
        assertEquals("http://foto", respuesta.fotoUrl());
        assertEquals(1.0, respuesta.latitud());
        assertEquals(2.0, respuesta.longitud());
        assertEquals(42, respuesta.creadoEn());
    }
}
