package com.electra.usuarios.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.electra.usuarios.client.Renombre;
import com.electra.usuarios.client.RegistrosDeUsuario;
import com.electra.usuarios.exception.Conflicto;
import com.electra.usuarios.exception.NoEncontrado;
import com.electra.usuarios.exception.Prohibido;
import com.electra.usuarios.exception.ServicioNoDisponible;
import com.electra.usuarios.exception.SolicitudInvalida;
import com.electra.usuarios.model.Rol;
import com.electra.usuarios.model.Usuario;
import com.electra.usuarios.repository.UsuarioRepository;
import feign.FeignException;
import feign.Request;
import feign.Response;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * El administrador cambia el login, el nombre y la contraseña de una cuenta. Los otros microservicios
 * se reemplazan por objetos falsos que anotan cada aviso de cambio de login (y pueden fallar).
 */
class GestionCuentasTest {

    /** Microservicio falso: anota los cambios recibidos; si [falla], responde como uno caído (503). */
    private static final class ServicioFalso implements RegistrosDeUsuario {
        private final String nombre;
        private final boolean falla;
        final List<String> cambios = new ArrayList<>();

        ServicioFalso(String nombre, boolean falla) {
            this.nombre = nombre;
            this.falla = falla;
        }

        @Override
        public String servicio() {
            return nombre;
        }

        @Override
        public Renombre.Resultado renombrar(String anterior, Renombre datos) {
            if (falla) {
                Request pedido = Request.create(Request.HttpMethod.PUT, "http://" + nombre, Map.of(), null, StandardCharsets.UTF_8, null);
                throw FeignException.errorStatus("renombrar", Response.builder()
                        .status(503).reason("caído").request(pedido).headers(Map.of()).build());
            }
            cambios.add(anterior + "->" + datos.nuevo());
            return new Renombre.Resultado(1);
        }
    }

    private final UsuarioRepository repositorio = mock(UsuarioRepository.class);
    private final BCryptPasswordEncoder cifrador = new BCryptPasswordEncoder(4);
    private final ServicioFalso pruebas = new ServicioFalso("pruebas-service", false);
    private final ServicioFalso protocolos = new ServicioFalso("protocolos-service", false);
    private Usuario camila;

    @BeforeEach
    void preparar() {
        Usuario admin = new Usuario("admin@demo.cl", "Admin", "hash", Rol.ADMINISTRADOR);
        camila = new Usuario("tec@demo.cl", "Camila", cifrador.encode("Vieja#2026"), Rol.TECNICO);
        when(repositorio.findByUsuario("admin@demo.cl")).thenReturn(Optional.of(admin));
        when(repositorio.findByUsuario("tec@demo.cl")).thenReturn(Optional.of(camila));
        when(repositorio.findByUsuario("sup@demo.cl")).thenReturn(Optional.of(new Usuario("sup@demo.cl", "Sup", "h", Rol.SUPERVISOR)));
        when(repositorio.existsByUsuario("sup@demo.cl")).thenReturn(true);
    }

    private GestionCuentas gestion(RegistrosDeUsuario... servicios) {
        return new GestionCuentas(repositorio, cifrador, List.of(servicios));
    }

    @Test
    @DisplayName("el admin cambia login, nombre y contraseña; los registros pasan al login nuevo")
    void cambiaTodo() {
        Usuario resultado = gestion(pruebas, protocolos)
                .actualizarCuenta(" tec@demo.cl ", " camila@demo.cl ", " Camila Rojas ", "Nueva#2026", "admin@demo.cl");

        assertEquals("camila@demo.cl", resultado.getUsuario());
        assertEquals("Camila Rojas", resultado.getNombre());
        assertTrue(cifrador.matches("Nueva#2026", resultado.getHashContrasena())); // se guarda cifrada
        assertEquals(List.of("tec@demo.cl->camila@demo.cl"), pruebas.cambios);
        assertEquals(List.of("tec@demo.cl->camila@demo.cl"), protocolos.cambios);
    }

    @Test
    @DisplayName("el login nuevo se guarda en minúsculas")
    void loginEnMinusculas() {
        Usuario resultado = gestion(pruebas, protocolos)
                .actualizarCuenta("tec@demo.cl", "Camila@Demo.CL", "Camila Rojas", null, "admin@demo.cl");

        assertEquals("camila@demo.cl", resultado.getUsuario());
        assertEquals(List.of("tec@demo.cl->camila@demo.cl"), pruebas.cambios);
    }

    @Test
    @DisplayName("con la contraseña vacía y el mismo login solo cambia el nombre, sin avisar a otros servicios")
    void soloNombre() {
        gestion(pruebas).actualizarCuenta("tec@demo.cl", "tec@demo.cl", "Camila R.", "", "admin@demo.cl");

        assertEquals("Camila R.", camila.getNombre());
        assertTrue(cifrador.matches("Vieja#2026", camila.getHashContrasena()));
        assertTrue(pruebas.cambios.isEmpty());
    }

    @Test
    @DisplayName("solo un administrador modifica cuentas")
    void soloAdmin() {
        assertThrows(Prohibido.class, () -> gestion(pruebas).actualizarCuenta("tec@demo.cl", "x@demo.cl", "X", null, "sup@demo.cl"));
        assertThrows(Prohibido.class, () -> gestion(pruebas).actualizarCuenta("tec@demo.cl", "x@demo.cl", "X", null, "nadie"));
        assertEquals("tec@demo.cl", camila.getUsuario());
    }

    @Test
    @DisplayName("se rechaza una cuenta inexistente, un login ocupado y una contraseña débil")
    void rechazos() {
        GestionCuentas g = gestion(pruebas);
        assertThrows(NoEncontrado.class, () -> g.actualizarCuenta("fantasma", "f@demo.cl", "F", null, "admin@demo.cl"));
        assertThrows(Conflicto.class, () -> g.actualizarCuenta("tec@demo.cl", "sup@demo.cl", "Camila", null, "admin@demo.cl"));
        assertThrows(SolicitudInvalida.class, () -> g.actualizarCuenta("tec@demo.cl", "c@demo.cl", "Camila", "debil", "admin@demo.cl"));
        // El login nuevo debe ser un correo completo como admin@demo.cl
        for (String malo : new String[] {"camila", "camila@demo", "camila@demo.c", "camila@demo.cl9", "camila@demo.cljjjjj"}) {
            assertThrows(SolicitudInvalida.class, () -> g.actualizarCuenta("tec@demo.cl", malo, "Camila", null, "admin@demo.cl"));
        }
        assertTrue(pruebas.cambios.isEmpty()); // ningún rechazo avisó a otros servicios

        assertEquals("tec@demo.cl", camila.getUsuario());
        assertTrue(pruebas.cambios.isEmpty()); // nada se tocó antes de validar
    }

    @Test
    @DisplayName("si un servicio no responde, se deshace lo cambiado y la cuenta queda igual")
    void servicioCaidoDeshace() {
        ServicioFalso archivosCaido = new ServicioFalso("archivos-service", true);

        ServicioNoDisponible error = assertThrows(ServicioNoDisponible.class, () -> gestion(pruebas, protocolos, archivosCaido)
                .actualizarCuenta("tec@demo.cl", "camila@demo.cl", "Camila", "Nueva#2026", "admin@demo.cl"));

        assertTrue(error.getMessage().contains("archivos-service"));
        // Cambió y luego volvió al login original:
        assertEquals(List.of("tec@demo.cl->camila@demo.cl", "camila@demo.cl->tec@demo.cl"), pruebas.cambios);
        assertEquals(List.of("tec@demo.cl->camila@demo.cl", "camila@demo.cl->tec@demo.cl"), protocolos.cambios);
        assertEquals("tec@demo.cl", camila.getUsuario());
        assertTrue(cifrador.matches("Vieja#2026", camila.getHashContrasena()));
    }

    @Test
    @DisplayName("si falla también el deshacer, igual se informa el error sin cambiar la cuenta")
    void deshacerFallido() {
        ServicioFalso caido = new ServicioFalso("pruebas-service", true);

        assertThrows(ServicioNoDisponible.class, () -> gestion(caido)
                .actualizarCuenta("tec@demo.cl", "camila@demo.cl", "Camila", null, "admin@demo.cl"));
        assertEquals("tec@demo.cl", camila.getUsuario());
    }
}
