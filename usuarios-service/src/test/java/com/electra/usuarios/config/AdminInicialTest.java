package com.electra.usuarios.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.electra.usuarios.model.Rol;
import com.electra.usuarios.model.Usuario;
import com.electra.usuarios.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/** Pruebas del administrador que se crea al arrancar cuando todavía no hay ninguno. */
class AdminInicialTest {

    private final UsuarioRepository repositorio = mock(UsuarioRepository.class);
    private final BCryptPasswordEncoder cifrador = new BCryptPasswordEncoder(4);
    private final AdminInicial inicial =
            new AdminInicial(repositorio, cifrador, " admin@demo.cl ", "Administrador Electra", "Admin#2026");

    @Test
    @DisplayName("sin administradores crea uno con la contraseña cifrada")
    void creaElPrimerAdministrador() {
        ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);

        inicial.run(null);

        verify(repositorio).save(guardado.capture());
        Usuario admin = guardado.getValue();
        assertEquals("admin@demo.cl", admin.getUsuario());
        assertEquals(Rol.ADMINISTRADOR, admin.getRol());
        assertTrue(cifrador.matches("Admin#2026", admin.getHashContrasena()));
    }

    @Test
    @DisplayName("si ya hay un administrador, o el login está ocupado, no crea nada")
    void noCreaSiYaHayAdministrador() {
        when(repositorio.existsByRol(Rol.ADMINISTRADOR)).thenReturn(true);
        assertFalse(inicial.crearSiFalta());

        when(repositorio.existsByRol(Rol.ADMINISTRADOR)).thenReturn(false);
        when(repositorio.existsByUsuario("admin@demo.cl")).thenReturn(true);
        assertFalse(inicial.crearSiFalta());

        verify(repositorio, never()).save(any());
    }
}
