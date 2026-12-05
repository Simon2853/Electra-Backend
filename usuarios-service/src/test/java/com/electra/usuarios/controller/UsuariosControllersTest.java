package com.electra.usuarios.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.electra.usuarios.exception.Bloqueado;
import com.electra.usuarios.exception.Conflicto;
import com.electra.usuarios.exception.ManejadorErrores;
import com.electra.usuarios.exception.NoAutorizado;
import com.electra.usuarios.exception.NoEncontrado;
import com.electra.usuarios.exception.Prohibido;
import com.electra.usuarios.exception.VerificacionFallida;
import com.electra.usuarios.model.Rol;
import com.electra.usuarios.model.Usuario;
import com.electra.usuarios.service.UsuarioService;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/**
 * Pruebas de los endpoints REST: se simula el servicio y se revisan el código HTTP, el JSON de
 * respuesta y las validaciones. MockMvc ejecuta los controladores sin levantar el servidor ni la BD.
 */
class UsuariosControllersTest {

    private final UsuarioService servicio = mock(UsuarioService.class);
    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new AuthController(servicio), new UsuarioController(servicio))
            .setControllerAdvice(new ManejadorErrores())
            .build();

    private final Usuario camila = crearCamila();

    private static Usuario crearCamila() {
        Usuario u = new Usuario("camila@duocuc.cl", "Camila Rojas", "hash", Rol.TECNICO);
        u.setId(1L);
        u.setCreadaEn(1_000);
        u.setPreguntaSeguridad("¿Cuál fue el nombre de tu primera mascota?");
        u.setHashRespuesta("hash");
        return u;
    }

    private ResultActions enviarPost(String ruta, String json) throws Exception {
        return mvc.perform(post(ruta).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions enviarPut(String ruta, String json) throws Exception {
        return mvc.perform(put(ruta).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    // ---------- /api/auth ----------

    @Test
    @DisplayName("POST registro responde 201 con la cuenta y sin la contraseña")
    void registroCreado() throws Exception {
        when(servicio.registrar(any())).thenReturn(camila);

        enviarPost("/api/auth/registro", """
                {"nombre":"Camila Rojas","usuario":"camila@duocuc.cl","contrasena":"Segura#2026",
                 "pregunta":"¿Cuál fue el nombre de tu primera mascota?","respuesta":"Firulais"}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuario").value("camila@duocuc.cl"))
                .andExpect(jsonPath("$.rol").value("tecnico"))
                .andExpect(jsonPath("$.tienePregunta").value(true))
                .andExpect(jsonPath("$.hashContrasena").doesNotExist())
                .andExpect(jsonPath("$.hashRespuesta").doesNotExist());
    }

    @Test
    @DisplayName("POST registro con datos inválidos responde 400 con el error de cada campo")
    void registroInvalido() throws Exception {
        enviarPost("/api/auth/registro", """
                {"nombre":"","usuario":"ana","contrasena":"123"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.nombre").value("El nombre es obligatorio"))
                .andExpect(jsonPath("$.campos.contrasena").value("La contraseña debe tener entre 8 y 20 caracteres"))
                .andExpect(jsonPath("$.campos.pregunta").value("La pregunta de seguridad es obligatoria"));

        verify(servicio, never()).registrar(any());
    }

    @Test
    @DisplayName("POST registro de un usuario existente responde 409")
    void registroRepetido() throws Exception {
        when(servicio.registrar(any())).thenThrow(new Conflicto("Ya existe una cuenta con el usuario ana"));

        enviarPost("/api/auth/registro", """
                {"nombre":"Ana","usuario":"ana","contrasena":"Segura#2026",
                 "pregunta":"¿Cuál fue tu primer trabajo?","respuesta":"Garzón"}""")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Ya existe una cuenta con el usuario ana"));
    }

    @Test
    @DisplayName("POST login correcto responde 200 y con credenciales malas 401")
    void login() throws Exception {
        when(servicio.iniciarSesion("camila@duocuc.cl", "123456")).thenReturn(camila);
        when(servicio.iniciarSesion("camila@duocuc.cl", "mala")).thenThrow(new NoAutorizado("Usuario o contraseña incorrectos"));

        enviarPost("/api/auth/login", """
                {"usuario":"camila@duocuc.cl","contrasena":"123456"}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Camila Rojas"));
        enviarPost("/api/auth/login", """
                {"usuario":"camila@duocuc.cl","contrasena":"mala"}""")
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("POST con un cuerpo que no es JSON responde 400")
    void cuerpoNoJson() throws Exception {
        enviarPost("/api/auth/login", "no es json")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El cuerpo de la solicitud no es un JSON válido"));
    }

    // ---------- /api/auth: recuperar contraseña ----------

    @Test
    @DisplayName("POST recuperación pregunta responde la pregunta de la cuenta")
    void recuperacionPregunta() throws Exception {
        when(servicio.preguntaDe("ana")).thenReturn("¿Cuál fue tu primer trabajo?");

        enviarPost("/api/auth/recuperacion/pregunta", """
                {"usuario":"ana"}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pregunta").value("¿Cuál fue tu primer trabajo?"));
    }

    @Test
    @DisplayName("POST recuperación verificar responde 204, 401 con intentos restantes o 429 con Retry-After")
    void recuperacionVerificar() throws Exception {
        doThrow(new VerificacionFallida(3)).when(servicio).verificarRespuesta("ana", "mala");
        doThrow(new Bloqueado(900)).when(servicio).verificarRespuesta("ana", "otra");
        String ruta = "/api/auth/recuperacion/verificar";

        enviarPost(ruta, """
                {"usuario":"ana","respuesta":"garzon"}""")
                .andExpect(status().isNoContent());
        enviarPost(ruta, """
                {"usuario":"ana","respuesta":"mala"}""")
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("X-Intentos-Restantes", "3"))
                .andExpect(jsonPath("$.mensaje").value("No pudimos verificar tu identidad"));
        enviarPost(ruta, """
                {"usuario":"ana","respuesta":"otra"}""")
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "900"));
    }

    @Test
    @DisplayName("POST restablecer responde 204 o 409 si la nueva es igual a la actual")
    void restablecer() throws Exception {
        doThrow(new Conflicto("La nueva contraseña debe ser distinta de la actual"))
                .when(servicio).restablecer("ana", "garzon", "Segura#2026");

        enviarPost("/api/auth/restablecer", """
                {"usuario":"ana","respuesta":"garzon","nueva":"Nueva#2027x"}""")
                .andExpect(status().isNoContent());
        enviarPost("/api/auth/restablecer", """
                {"usuario":"ana","respuesta":"garzon","nueva":"Segura#2026"}""")
                .andExpect(status().isConflict());
        verify(servicio).restablecer("ana", "garzon", "Nueva#2027x");
    }

    @Test
    @DisplayName("POST restablecer sin respuesta responde 400 sin llamar al servicio")
    void restablecerSinRespuesta() throws Exception {
        enviarPost("/api/auth/restablecer", """
                {"usuario":"ana","respuesta":"","nueva":"Nueva#2027x"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.respuesta").value("La respuesta es obligatoria"));

        verify(servicio, never()).restablecer(anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("PUT pregunta responde 204 o 401 según la contraseña")
    void configurarPregunta() throws Exception {
        doThrow(new NoAutorizado("La contraseña no es correcta"))
                .when(servicio).configurarPregunta(eq("ana"), eq("mala"), anyString(), anyString());

        enviarPut("/api/usuarios/ana/pregunta", """
                {"contrasena":"Segura#2026","pregunta":"¿Cuál fue tu primer trabajo?","respuesta":"Garzón"}""")
                .andExpect(status().isNoContent());
        enviarPut("/api/usuarios/ana/pregunta", """
                {"contrasena":"mala","pregunta":"¿Cuál fue tu primer trabajo?","respuesta":"Garzón"}""")
                .andExpect(status().isUnauthorized());
        verify(servicio).configurarPregunta("ana", "Segura#2026", "¿Cuál fue tu primer trabajo?", "Garzón");
    }

    // ---------- /api/usuarios ----------

    @Test
    @DisplayName("GET usuarios lista las cuentas")
    void listar() throws Exception {
        when(servicio.listar()).thenReturn(List.of(camila));

        mvc.perform(get("/api/usuarios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].usuario").value("camila@duocuc.cl"));
    }

    @Test
    @DisplayName("GET de un usuario inexistente responde 404")
    void obtenerInexistente() throws Exception {
        when(servicio.buscar("nadie")).thenThrow(new NoEncontrado("No existe el usuario nadie"));

        mvc.perform(get("/api/usuarios/nadie"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.estado").value(404));
    }

    @Test
    @DisplayName("GET de un usuario existente devuelve sus datos")
    void obtenerExistente() throws Exception {
        when(servicio.buscar("camila@duocuc.cl")).thenReturn(camila);

        mvc.perform(get("/api/usuarios/camila@duocuc.cl"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.creadaEn").value(1_000));
    }

    @Test
    @DisplayName("PUT nombre y avatar devuelven la cuenta actualizada")
    void actualizarPerfil() throws Exception {
        when(servicio.actualizarNombre("ana", "Ana María")).thenReturn(camila);
        when(servicio.actualizarAvatar(eq("ana"), any())).thenReturn(camila);

        enviarPut("/api/usuarios/ana/nombre", """
                {"nombre":"Ana María"}""").andExpect(status().isOk());
        enviarPut("/api/usuarios/ana/avatar", """
                {"color":"#FFF","fondo":"#000"}""").andExpect(status().isOk());
    }

    @Test
    @DisplayName("PUT rol lo hace un administrador; otro rol responde 403 y sin solicitante 400")
    void cambiarRol() throws Exception {
        when(servicio.actualizarRol("ana", "supervisor", "admin")).thenReturn(camila);
        when(servicio.actualizarRol("ana", "admin", "ana"))
                .thenThrow(new Prohibido("Solo un administrador puede cambiar roles"));

        enviarPut("/api/usuarios/ana/rol", """
                {"rol":"supervisor","solicitante":"admin"}""").andExpect(status().isOk());
        enviarPut("/api/usuarios/ana/rol", """
                {"rol":"admin","solicitante":"ana"}""")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value("Solo un administrador puede cambiar roles"));
        enviarPut("/api/usuarios/ana/rol", """
                {"rol":"admin"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.solicitante").value("El solicitante es obligatorio"));
    }

    @Test
    @DisplayName("POST registro con un rol en el cuerpo lo ignora: no llega al servicio")
    void registroIgnoraRol() throws Exception {
        when(servicio.registrar(any())).thenReturn(camila);

        enviarPost("/api/auth/registro", """
                {"nombre":"Ana","usuario":"ana","contrasena":"Segura#2026","rol":"admin",
                 "pregunta":"¿Cuál fue tu primer trabajo?","respuesta":"Garzón"}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("tecnico"));
    }

    @Test
    @DisplayName("PUT contraseña responde 204 o 401 según la contraseña actual")
    void cambiarContrasena() throws Exception {
        doThrow(new NoAutorizado("La contraseña actual no es correcta"))
                .when(servicio).cambiarContrasena("ana", "mala", "nueva123");

        enviarPut("/api/usuarios/ana/contrasena", """
                {"actual":"123456","nueva":"nueva123"}""").andExpect(status().isNoContent());
        enviarPut("/api/usuarios/ana/contrasena", """
                {"actual":"mala","nueva":"nueva123"}""").andExpect(status().isUnauthorized());
        verify(servicio).cambiarContrasena("ana", "123456", "nueva123");
    }
}
