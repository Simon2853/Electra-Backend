package com.electra.usuarios.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.electra.usuarios.dto.AvatarDto;
import com.electra.usuarios.dto.RegistroRequest;
import com.electra.usuarios.exception.Bloqueado;
import com.electra.usuarios.exception.Conflicto;
import com.electra.usuarios.exception.NoAutorizado;
import com.electra.usuarios.exception.NoEncontrado;
import com.electra.usuarios.exception.Prohibido;
import com.electra.usuarios.exception.SolicitudInvalida;
import com.electra.usuarios.exception.VerificacionFallida;
import com.electra.usuarios.model.PreguntasSeguridad;
import com.electra.usuarios.model.Rol;
import com.electra.usuarios.model.Usuario;
import com.electra.usuarios.repository.UsuarioRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Pruebas de las reglas de negocio de UsuarioService. El repositorio es un mock (no hay BD);
 * el cifrador es el BCrypt real para comprobar que la contraseña nunca se guarda en texto plano.
 */
class UsuarioServiceTest {

    private static final String CAMILA = "camila@duocuc.cl";
    private static final String MASCOTA = PreguntasSeguridad.CATALOGO.get(0);

    private final UsuarioRepository repositorio = mock(UsuarioRepository.class);
    private final BCryptPasswordEncoder cifrador = new BCryptPasswordEncoder(4); // costo bajo: misma lógica, pruebas más rápidas
    private long ahora = 1_000L;
    private LimiteIntentos limite;
    private UsuarioService servicio;

    private Usuario cuenta(String usuario, String nombre, String pregunta, String respuesta) {
        Usuario cuenta = new Usuario(usuario, nombre, cifrador.encode("Segura#2026"), Rol.TECNICO);
        cuenta.setId(1L);
        cuenta.setPreguntaSeguridad(pregunta);
        cuenta.setHashRespuesta(respuesta == null ? null : cifrador.encode(respuesta));
        return cuenta;
    }

    private Usuario cuenta() {
        return cuenta(CAMILA, "Camila Rojas", MASCOTA, "firulais");
    }

    private Usuario cuentaSinPregunta(String usuario) {
        return cuenta(usuario, "Camila Rojas", null, null);
    }

    private void existe(Usuario cuenta) {
        when(repositorio.findByUsuario(cuenta.getUsuario())).thenReturn(Optional.of(cuenta));
    }

    private static RegistroRequest registro(String usuario, String contrasena, String pregunta) {
        return new RegistroRequest("Ana", usuario, contrasena, pregunta, "Firulais");
    }

    @BeforeEach
    void preparar() {
        limite = new LimiteIntentos(() -> ahora);
        servicio = new UsuarioService(repositorio, cifrador, limite, () -> ahora);
        when(repositorio.save(any(Usuario.class))).thenAnswer(llamada -> llamada.getArgument(0));
    }

    // ---------- registrar ----------

    @Test
    @DisplayName("registrar guarda la cuenta con contraseña y respuesta cifradas y rol técnico por defecto")
    void registrarCifraYUsaRolPorDefecto() {
        when(repositorio.existsByUsuario(CAMILA)).thenReturn(false);
        ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);

        servicio.registrar(new RegistroRequest(" Camila Rojas ", " camila@duocuc.cl ", "Segura#2026", MASCOTA, "  Firuláis "));

        verify(repositorio).save(guardado.capture());
        Usuario u = guardado.getValue();
        assertEquals(CAMILA, u.getUsuario());
        assertEquals("Camila Rojas", u.getNombre());
        assertEquals(Rol.TECNICO, u.getRol());
        assertEquals(1_000L, u.getCreadaEn());
        assertNotEquals("Segura#2026", u.getHashContrasena());
        assertTrue(cifrador.matches("Segura#2026", u.getHashContrasena()));
        assertEquals(MASCOTA, u.getPreguntaSeguridad());
        // La respuesta se guarda normalizada: sin espacios extra, mayúsculas ni tildes.
        assertTrue(cifrador.matches("firulais", u.getHashRespuesta()));
        assertTrue(u.tienePregunta());
    }

    @Test
    @DisplayName("registrar crea siempre la cuenta como técnico: el rol no se elige al registrarse")
    void registrarSiempreComoTecnico() {
        when(repositorio.existsByUsuario(anyString())).thenReturn(false);

        assertEquals(Rol.TECNICO, servicio.registrar(registro("ana", "Segura#2026", MASCOTA)).getRol());
    }

    @Test
    @DisplayName("registrar rechaza un usuario repetido")
    void registrarRechazaRepetido() {
        when(repositorio.existsByUsuario(CAMILA)).thenReturn(true);

        assertThrows(Conflicto.class, () -> servicio.registrar(registro(CAMILA, "Segura#2026", MASCOTA)));
        verify(repositorio, never()).save(any());
    }

    @Test
    @DisplayName("registrar rechaza una pregunta fuera del catálogo y una contraseña débil")
    void registrarRechazaDatosInvalidos() {
        when(repositorio.existsByUsuario(anyString())).thenReturn(false);

        assertThrows(SolicitudInvalida.class, () -> servicio.registrar(registro("ana", "Segura#2026", "¿Color favorito?")));
        SolicitudInvalida debil = assertThrows(SolicitudInvalida.class,
                () -> servicio.registrar(registro("ana", "segura2026", MASCOTA)));
        assertEquals("La contraseña debe incluir al menos una letra mayúscula", debil.getMessage());
        verify(repositorio, never()).save(any());
    }

    // ---------- iniciarSesion ----------

    @Test
    @DisplayName("iniciarSesion devuelve la cuenta con credenciales correctas")
    void iniciarSesionCorrecta() {
        existe(cuenta());

        assertEquals("Camila Rojas", servicio.iniciarSesion(" camila@duocuc.cl ", "Segura#2026").getNombre());
    }

    @Test
    @DisplayName("iniciarSesion rechaza una contraseña incorrecta")
    void iniciarSesionContrasenaIncorrecta() {
        existe(cuenta());

        assertThrows(NoAutorizado.class, () -> servicio.iniciarSesion(CAMILA, "otra"));
    }

    @Test
    @DisplayName("iniciarSesion rechaza un usuario inexistente con el mismo error")
    void iniciarSesionUsuarioInexistente() {
        when(repositorio.findByUsuario("nadie")).thenReturn(Optional.empty());

        NoAutorizado error = assertThrows(NoAutorizado.class, () -> servicio.iniciarSesion("nadie", "Segura#2026"));
        assertEquals("Usuario o contraseña incorrectos", error.getMessage());
    }

    // ---------- recuperar contraseña ----------

    @Test
    @DisplayName("preguntaDe devuelve la pregunta de la cuenta")
    void preguntaDeCuentaExistente() {
        existe(cuenta());

        assertEquals(MASCOTA, servicio.preguntaDe(" camila@duocuc.cl "));
    }

    @Test
    @DisplayName("preguntaDe con un usuario inexistente devuelve siempre la misma pregunta señuelo del catálogo")
    void preguntaDeUsuarioInexistente() {
        when(repositorio.findByUsuario(anyString())).thenReturn(Optional.empty());

        String primera = servicio.preguntaDe("nadie");
        assertTrue(PreguntasSeguridad.CATALOGO.contains(primera));
        assertEquals(primera, servicio.preguntaDe("nadie"));
        assertEquals(primera, servicio.preguntaDe("NADIE"));
    }

    @Test
    @DisplayName("preguntaDe con una cuenta sin pregunta también responde un señuelo")
    void preguntaDeCuentaSinPregunta() {
        existe(cuentaSinPregunta("antigua"));

        assertEquals(PreguntasSeguridad.senuelo("antigua"), servicio.preguntaDe("antigua"));
    }

    @Test
    @DisplayName("verificarRespuesta acepta la respuesta sin importar mayúsculas, tildes ni espacios")
    void verificarRespuestaNormalizada() {
        existe(cuenta());

        assertDoesNotThrow(() -> servicio.verificarRespuesta(CAMILA, "  FIRULÁIS "));
    }

    @Test
    @DisplayName("verificarRespuesta incorrecta informa los intentos que quedan")
    void verificarRespuestaIncorrecta() {
        existe(cuenta());

        VerificacionFallida primero = assertThrows(VerificacionFallida.class, () -> servicio.verificarRespuesta(CAMILA, "otra"));
        VerificacionFallida segundo = assertThrows(VerificacionFallida.class, () -> servicio.verificarRespuesta(CAMILA, "otra"));

        assertEquals(4, primero.getIntentosRestantes());
        assertEquals(3, segundo.getIntentosRestantes());
        assertEquals("4", primero.getCabeceras().get("X-Intentos-Restantes"));
    }

    @Test
    @DisplayName("un usuario inexistente falla igual que una respuesta incorrecta")
    void usuarioInexistenteFallaIgual() {
        when(repositorio.findByUsuario("nadie")).thenReturn(Optional.empty());

        VerificacionFallida error = assertThrows(VerificacionFallida.class, () -> servicio.verificarRespuesta("nadie", "firulais"));
        assertEquals(4, error.getIntentosRestantes());
        assertEquals("No pudimos verificar tu identidad", error.getMessage());
    }

    @Test
    @DisplayName("tras 5 fallos queda bloqueado 15 minutos, incluso con la respuesta correcta")
    void bloqueoTrasCincoFallos() {
        existe(cuenta());
        for (int i = 0; i < 4; i++) {
            assertThrows(VerificacionFallida.class, () -> servicio.verificarRespuesta(CAMILA, "otra"));
        }

        Bloqueado quinto = assertThrows(Bloqueado.class, () -> servicio.verificarRespuesta(CAMILA, "otra"));
        assertEquals(900, quinto.getSegundos());
        assertEquals("900", quinto.getCabeceras().get("Retry-After"));
        assertThrows(Bloqueado.class, () -> servicio.verificarRespuesta(CAMILA, "firulais"));

        ahora += LimiteIntentos.BLOQUEO_MS;
        assertDoesNotThrow(() -> servicio.verificarRespuesta(CAMILA, "firulais")); // pasado el bloqueo vuelve a funcionar
    }

    @Test
    @DisplayName("una respuesta correcta reinicia el contador de fallos")
    void respuestaCorrectaReiniciaContador() {
        existe(cuenta());
        for (int i = 0; i < 3; i++) {
            assertThrows(VerificacionFallida.class, () -> servicio.verificarRespuesta(CAMILA, "otra"));
        }

        servicio.verificarRespuesta(CAMILA, "firulais");

        VerificacionFallida error = assertThrows(VerificacionFallida.class, () -> servicio.verificarRespuesta(CAMILA, "otra"));
        assertEquals(4, error.getIntentosRestantes());
    }

    @Test
    @DisplayName("restablecer cambia la contraseña con la respuesta correcta")
    void restablecerCorrecto() {
        Usuario existente = cuenta();
        existe(existente);

        servicio.restablecer(CAMILA, "Firulais", "Nueva#2027x");

        assertTrue(cifrador.matches("Nueva#2027x", existente.getHashContrasena()));
    }

    @Test
    @DisplayName("restablecer con respuesta incorrecta no cambia la contraseña")
    void restablecerRespuestaIncorrecta() {
        Usuario existente = cuenta();
        existe(existente);

        assertThrows(VerificacionFallida.class, () -> servicio.restablecer(CAMILA, "otra", "Nueva#2027x"));
        assertTrue(cifrador.matches("Segura#2026", existente.getHashContrasena()));
    }

    @Test
    @DisplayName("restablecer rechaza una contraseña igual a la actual o débil")
    void restablecerRechazaIgualODebil() {
        existe(cuenta());

        Conflicto igual = assertThrows(Conflicto.class, () -> servicio.restablecer(CAMILA, "firulais", "Segura#2026"));
        assertEquals("La nueva contraseña debe ser distinta de la actual", igual.getMessage());
        assertThrows(SolicitudInvalida.class, () -> servicio.restablecer(CAMILA, "firulais", "nueva2027x"));
    }

    @Test
    @DisplayName("restablecer en una cuenta sin pregunta nunca se verifica")
    void restablecerCuentaSinPregunta() {
        existe(cuentaSinPregunta("antigua"));

        assertThrows(VerificacionFallida.class,
                () -> servicio.restablecer("antigua", "respuesta-senuelo-electra", "Nueva#2027x"));
    }

    @Test
    @DisplayName("configurarPregunta exige la contraseña y guarda la respuesta cifrada")
    void configurarPreguntaExigeContrasena() {
        Usuario antigua = cuentaSinPregunta(CAMILA);
        existe(antigua);
        String ciudad = PreguntasSeguridad.CATALOGO.get(1);

        assertThrows(NoAutorizado.class, () -> servicio.configurarPregunta(CAMILA, "mala", ciudad, "Talca"));
        assertFalse(antigua.tienePregunta());

        servicio.configurarPregunta(CAMILA, "Segura#2026", ciudad, " Talca ");

        assertEquals(ciudad, antigua.getPreguntaSeguridad());
        assertTrue(cifrador.matches("talca", antigua.getHashRespuesta()));
    }

    @Test
    @DisplayName("configurarPregunta rechaza preguntas fuera del catálogo y respuestas muy cortas")
    void configurarPreguntaRechazaInvalidas() {
        existe(cuenta());

        assertThrows(SolicitudInvalida.class, () -> servicio.configurarPregunta(CAMILA, "Segura#2026", "¿Otra?", "Talca"));
        assertThrows(SolicitudInvalida.class, () -> servicio.configurarPregunta(CAMILA, "Segura#2026", MASCOTA, " a "));
    }

    // ---------- cambiar contraseña con sesión ----------

    @Test
    @DisplayName("cambiarContrasena exige la contraseña actual correcta")
    void cambiarContrasenaExigeActual() {
        Usuario existente = cuenta();
        existe(existente);

        assertThrows(NoAutorizado.class, () -> servicio.cambiarContrasena(CAMILA, "mala", "Nueva#2027x"));
        servicio.cambiarContrasena(CAMILA, "Segura#2026", "Nueva#2027x");

        assertTrue(cifrador.matches("Nueva#2027x", existente.getHashContrasena()));
    }

    @Test
    @DisplayName("cambiarContrasena rechaza repetir la actual")
    void cambiarContrasenaRechazaRepetir() {
        existe(cuenta());

        assertThrows(Conflicto.class, () -> servicio.cambiarContrasena(CAMILA, "Segura#2026", "Segura#2026"));
    }

    // ---------- consultas y perfil ----------

    @Test
    @DisplayName("buscar lanza NoEncontrado si el usuario no existe")
    void buscarInexistente() {
        when(repositorio.findByUsuario("nadie")).thenReturn(Optional.empty());

        assertThrows(NoEncontrado.class, () -> servicio.buscar("nadie"));
    }

    @Test
    @DisplayName("listar devuelve las cuentas en el orden del repositorio")
    void listarEnOrden() {
        when(repositorio.findAllByOrderByNombreAsc()).thenReturn(List.of(
                cuenta(CAMILA, "Ana", MASCOTA, "x"), cuenta(CAMILA, "Beto", MASCOTA, "x")));

        assertEquals(List.of("Ana", "Beto"), servicio.listar().stream().map(Usuario::getNombre).toList());
    }

    @Test
    @DisplayName("actualizarNombre guarda el nombre sin espacios sobrantes")
    void actualizarNombre() {
        existe(cuenta());

        assertEquals("Camila R.", servicio.actualizarNombre(CAMILA, "  Camila R. ").getNombre());
    }

    @Test
    @DisplayName("actualizarAvatar reemplaza colores y foto")
    void actualizarAvatar() {
        existe(cuenta());

        Usuario actualizado = servicio.actualizarAvatar(CAMILA, new AvatarDto("#FFFFFF", "#0033A0", "http://foto"));

        assertEquals("#FFFFFF", actualizado.getAvatarColor());
        assertEquals("#0033A0", actualizado.getAvatarFondo());
        assertEquals("http://foto", actualizado.getAvatarFoto());
    }

    private Usuario admin() {
        Usuario admin = cuenta("admin@duocuc.cl", "Admin", MASCOTA, "x");
        admin.setRol(Rol.ADMINISTRADOR);
        existe(admin);
        return admin;
    }

    @Test
    @DisplayName("un administrador cambia el rol de otra cuenta y se rechazan claves desconocidas")
    void adminCambiaRol() {
        admin();
        existe(cuenta());

        assertEquals(Rol.SUPERVISOR, servicio.actualizarRol(CAMILA, "supervisor", " admin@duocuc.cl ").getRol());
        assertEquals(Rol.AUDITOR, servicio.actualizarRol(CAMILA, "auditor", "admin@duocuc.cl").getRol());
        assertThrows(SolicitudInvalida.class, () -> servicio.actualizarRol(CAMILA, "root", "admin@duocuc.cl"));
    }

    @Test
    @DisplayName("quien no es administrador, o no existe, no puede cambiar roles (ni el suyo)")
    void noAdminNoCambiaRoles() {
        Usuario camila = cuenta();
        existe(camila);
        when(repositorio.findByUsuario("nadie")).thenReturn(Optional.empty());

        Prohibido propio = assertThrows(Prohibido.class, () -> servicio.actualizarRol(CAMILA, "admin", CAMILA));
        assertEquals("Solo un administrador puede cambiar roles", propio.getMessage());
        assertThrows(Prohibido.class, () -> servicio.actualizarRol(CAMILA, "admin", "nadie"));
        assertEquals(Rol.TECNICO, camila.getRol());
    }

    @Test
    @DisplayName("un administrador no puede cambiar su propio rol: siempre queda al menos uno")
    void adminNoCambiaSuRol() {
        Usuario admin = admin();

        assertThrows(Conflicto.class, () -> servicio.actualizarRol("admin@duocuc.cl", "tecnico", "admin@duocuc.cl"));
        assertEquals(Rol.ADMINISTRADOR, admin.getRol());
    }

    // ---------- reglas de apoyo ----------

    @Test
    @DisplayName("ReglasContrasena pide largo, mayúscula, minúscula, número y carácter especial")
    void reglasContrasena() {
        assertEquals("La contraseña debe tener entre 8 y 20 caracteres", ReglasContrasena.error("Ab#1"));
        assertEquals("La contraseña debe incluir al menos una letra minúscula", ReglasContrasena.error("SEGURA#2026"));
        assertEquals("La contraseña debe incluir al menos un número", ReglasContrasena.error("Segura#Clave"));
        assertEquals("La contraseña debe incluir al menos un carácter especial", ReglasContrasena.error("Segura2026"));
        assertNull(ReglasContrasena.error("Segura#2026"));
    }

    @Test
    @DisplayName("LimiteIntentos comparte el contador sin distinguir mayúsculas y redondea los segundos hacia arriba")
    void limiteIntentosSinMayusculas() {
        for (int i = 0; i < LimiteIntentos.MAX_INTENTOS; i++) {
            limite.registrarFallo(i % 2 == 0 ? "Camila" : " camila ");
        }

        assertEquals(900, limite.segundosBloqueo("CAMILA"));
        ahora += 899_500;
        assertEquals(1, limite.segundosBloqueo("camila"));
        ahora += 500;
        assertEquals(0, limite.segundosBloqueo("camila"));
        assertEquals(4, limite.registrarFallo("camila")); // bloqueo vencido: el contador parte de cero
    }
}
