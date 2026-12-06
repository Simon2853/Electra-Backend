package com.electra.usuarios.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electra.usuarios.dto.UsuarioResponse;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas de los roles y de la conversión de la entidad a la respuesta JSON. */
class RolTest {

    @Test
    @DisplayName("desdeClave reconoce las claves que usa la app")
    void desdeClaveReconoceLasClaves() {
        assertEquals(Optional.of(Rol.TECNICO), Rol.desdeClave("tecnico"));
        assertEquals(Optional.of(Rol.SUPERVISOR), Rol.desdeClave("supervisor"));
        assertEquals(Optional.of(Rol.ADMINISTRADOR), Rol.desdeClave("admin"));
        assertEquals(Optional.of(Rol.AUDITOR), Rol.desdeClave("auditor"));
        assertTrue(Rol.desdeClave("jefe").isEmpty());
        assertTrue(Rol.desdeClave(null).isEmpty());
    }

    @Test
    @DisplayName("solo el técnico ve únicamente sus propios registros")
    void soloElTecnicoVeSusRegistros() {
        assertFalse(Rol.TECNICO.veRegistrosDeTodos());
        assertTrue(Rol.SUPERVISOR.veRegistrosDeTodos());
        assertTrue(Rol.ADMINISTRADOR.veRegistrosDeTodos());
        assertTrue(Rol.AUDITOR.veRegistrosDeTodos()); // consulta todo, aunque no modifique nada
    }

    @Test
    @DisplayName("la respuesta usa la clave del rol y nunca expone el hash")
    void respuestaSinHash() {
        Usuario usuario = new Usuario("ana", "Ana", "secreto", Rol.SUPERVISOR);
        usuario.setId(7L);
        usuario.setCreadaEn(5);

        UsuarioResponse respuesta = UsuarioResponse.de(usuario);

        assertEquals("supervisor", respuesta.rol());
        assertTrue(respuesta.veRegistrosDeTodos());
        assertEquals(7, respuesta.id());
        assertFalse(respuesta.toString().contains("secreto"));
    }
}
