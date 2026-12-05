package com.electra.protocolos.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electra.protocolos.Datos;
import com.electra.protocolos.dto.ProtocoloResponse;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas del número correlativo, la visibilidad por rol, los permisos y la conversión a JSON. */
class ModeloTest {

    @Test
    @DisplayName("el número se forma con el id y seis dígitos")
    void numeroConSeisDigitos() {
        assertEquals("#000001", NumeroProtocolo.desdeId(1));
        assertEquals("#000123", NumeroProtocolo.desdeId(123));
        assertEquals("#1234567", NumeroProtocolo.desdeId(1_234_567));
    }

    @Test
    @DisplayName("normalizar acepta el número con o sin almohadilla y ceros")
    void normalizarNumero() {
        assertEquals(Optional.of("#000123"), NumeroProtocolo.normalizar("123"));
        assertEquals(Optional.of("#000123"), NumeroProtocolo.normalizar("000123"));
        assertEquals(Optional.of("#000123"), NumeroProtocolo.normalizar(" #000123 "));
        assertTrue(NumeroProtocolo.normalizar("abc").isEmpty());
        assertTrue(NumeroProtocolo.normalizar("0").isEmpty());
    }

    @Test
    @DisplayName("el técnico ve solo lo suyo y quien ve todo, desde la creación de su cuenta")
    void visibilidadPorRol() {
        Alcance tecnico = new Alcance("camila", false, 0);
        Alcance supervisor = new Alcance("jefe", true, 500);

        assertEquals("camila", tecnico.creador());
        assertNull(tecnico.creadosDesde());
        assertTrue(tecnico.puedeVer(Datos.protocolo(123, "camila")));
        assertFalse(tecnico.puedeVer(Datos.protocolo(123, "otro")));

        assertNull(supervisor.creador());
        assertEquals(500L, supervisor.creadosDesde());
        assertTrue(supervisor.puedeVer(Datos.protocolo(123, "otro", EstadoProtocolo.EN_TERRENO, 500)));
        assertFalse(supervisor.puedeVer(Datos.protocolo(123, "otro", EstadoProtocolo.EN_TERRENO, 499)));
    }

    @Test
    @DisplayName("permisos por rol iguales a los de la app")
    void permisosPorRol() {
        assertTrue(Datos.TECNICO.puedeCrearProtocolos());
        assertFalse(Datos.TECNICO.puedeFormalizar());
        assertFalse(Datos.SUPERVISOR.puedeCrearProtocolos());
        assertTrue(Datos.SUPERVISOR.puedeFormalizar());
        assertTrue(Datos.ADMIN.puedeCrearProtocolos());
        assertTrue(Datos.ADMIN.puedeFormalizar());
    }

    @Test
    @DisplayName("la respuesta copia los campos y marca el formalizado")
    void respuestaFormalizado() {
        Protocolo protocolo = Datos.protocolo(123, Datos.TECNICO.usuario(), EstadoProtocolo.FORMALIZADO);
        protocolo.setFormalizadoPor("jefe");
        protocolo.setFormalizadoEn(9L);

        ProtocoloResponse respuesta = ProtocoloResponse.de(protocolo);

        assertTrue(protocolo.estaFormalizado());
        assertEquals("#000123", respuesta.numero());
        assertEquals("Formalizado", respuesta.estado());
        assertEquals("jefe", respuesta.formalizadoPor());
        assertEquals(9L, respuesta.formalizadoEn());
    }
}
