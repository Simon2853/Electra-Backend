package com.electra.usuarios.service

import com.electra.usuarios.dto.AvatarDto
import com.electra.usuarios.dto.RegistroRequest
import com.electra.usuarios.exception.Bloqueado
import com.electra.usuarios.exception.Conflicto
import com.electra.usuarios.exception.NoAutorizado
import com.electra.usuarios.exception.NoEncontrado
import com.electra.usuarios.exception.SolicitudInvalida
import com.electra.usuarios.exception.VerificacionFallida
import com.electra.usuarios.model.PreguntasSeguridad
import com.electra.usuarios.model.Rol
import com.electra.usuarios.model.Usuario
import com.electra.usuarios.repository.UsuarioRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Pruebas de las reglas de negocio de UsuarioService. El repositorio es un mock (no hay BD);
 * el cifrador es el BCrypt real para comprobar que la contraseña nunca se guarda en texto plano.
 */
class UsuarioServiceTest {

    private val repositorio = mockk<UsuarioRepository>()
    private val cifrador = BCryptPasswordEncoder(4) // costo bajo: misma lógica, pruebas más rápidas
    private var ahora = 1_000L
    private lateinit var limite: LimiteIntentos
    private lateinit var servicio: UsuarioService

    private val mascota = PreguntasSeguridad.CATALOGO[0]

    private fun cuenta(
        usuario: String = "camila@duocuc.cl",
        nombre: String = "Camila Rojas",
        contrasena: String = "Segura#2026",
        rol: Rol = Rol.TECNICO,
        pregunta: String? = mascota,
        respuesta: String? = "firulais"
    ) = Usuario(
        id = 1, usuario = usuario, nombre = nombre, hashContrasena = cifrador.encode(contrasena)!!, rol = rol,
        preguntaSeguridad = pregunta, hashRespuesta = respuesta?.let { cifrador.encode(it) }
    )

    private fun registro(
        nombre: String = "Ana",
        usuario: String = "ana",
        contrasena: String = "Segura#2026",
        rol: String? = null,
        pregunta: String = mascota,
        respuesta: String = "Firulais"
    ) = RegistroRequest(nombre, usuario, contrasena, rol, pregunta, respuesta)

    @BeforeEach
    fun preparar() {
        limite = LimiteIntentos { ahora }
        servicio = UsuarioService(repositorio, cifrador, limite, reloj = { ahora })
        every { repositorio.save(any()) } answers { firstArg() }
    }

    // ---------- registrar ----------

    @Test
    fun `registrar guarda la cuenta con contraseña y respuesta cifradas y rol tecnico por defecto`() {
        every { repositorio.existsByUsuario("camila@duocuc.cl") } returns false
        val guardado = slot<Usuario>()
        every { repositorio.save(capture(guardado)) } answers { firstArg() }

        servicio.registrar(registro(nombre = " Camila Rojas ", usuario = " camila@duocuc.cl ", respuesta = "  Firuláis "))

        with(guardado.captured) {
            assertEquals("camila@duocuc.cl", usuario)
            assertEquals("Camila Rojas", nombre)
            assertEquals(Rol.TECNICO, rol)
            assertEquals(1_000L, creadaEn)
            assertNotEquals("Segura#2026", hashContrasena)
            assertTrue(cifrador.matches("Segura#2026", hashContrasena))
            assertEquals(mascota, preguntaSeguridad)
            // La respuesta se guarda normalizada: sin espacios extra, mayúsculas ni tildes.
            assertTrue(cifrador.matches("firulais", hashRespuesta))
            assertTrue(tienePregunta)
        }
    }

    @Test
    fun `registrar respeta el rol indicado`() {
        every { repositorio.existsByUsuario(any()) } returns false

        assertEquals(Rol.SUPERVISOR, servicio.registrar(registro(rol = "supervisor")).rol)
    }

    @Test
    fun `registrar rechaza un usuario repetido`() {
        every { repositorio.existsByUsuario("camila@duocuc.cl") } returns true

        assertThrows<Conflicto> { servicio.registrar(registro(usuario = "camila@duocuc.cl")) }
        verify(exactly = 0) { repositorio.save(any()) }
    }

    @Test
    fun `registrar rechaza un rol desconocido, una pregunta fuera del catalogo y una contraseña debil`() {
        every { repositorio.existsByUsuario(any()) } returns false

        assertThrows<SolicitudInvalida> { servicio.registrar(registro(rol = "jefe")) }
        assertThrows<SolicitudInvalida> { servicio.registrar(registro(pregunta = "¿Color favorito?")) }
        val debil = assertThrows<SolicitudInvalida> { servicio.registrar(registro(contrasena = "segura2026")) }
        assertEquals("La contraseña debe incluir al menos una letra mayúscula", debil.message)
        verify(exactly = 0) { repositorio.save(any()) }
    }

    // ---------- iniciarSesion ----------

    @Test
    fun `iniciarSesion devuelve la cuenta con credenciales correctas`() {
        every { repositorio.findByUsuario("camila@duocuc.cl") } returns cuenta()

        assertEquals("Camila Rojas", servicio.iniciarSesion(" camila@duocuc.cl ", "Segura#2026").nombre)
    }

    @Test
    fun `iniciarSesion rechaza una contraseña incorrecta`() {
        every { repositorio.findByUsuario("camila@duocuc.cl") } returns cuenta()

        assertThrows<NoAutorizado> { servicio.iniciarSesion("camila@duocuc.cl", "otra") }
    }

    @Test
    fun `iniciarSesion rechaza un usuario inexistente con el mismo error`() {
        every { repositorio.findByUsuario("nadie") } returns null

        val error = assertThrows<NoAutorizado> { servicio.iniciarSesion("nadie", "Segura#2026") }
        assertEquals("Usuario o contraseña incorrectos", error.message)
    }

    // ---------- recuperar contraseña ----------

    @Test
    fun `preguntaDe devuelve la pregunta de la cuenta`() {
        every { repositorio.findByUsuario("camila@duocuc.cl") } returns cuenta()

        assertEquals(mascota, servicio.preguntaDe(" camila@duocuc.cl "))
    }

    @Test
    fun `preguntaDe con un usuario inexistente devuelve siempre la misma pregunta señuelo del catalogo`() {
        every { repositorio.findByUsuario(any()) } returns null

        val primera = servicio.preguntaDe("nadie")
        assertTrue(primera in PreguntasSeguridad.CATALOGO)
        assertEquals(primera, servicio.preguntaDe("nadie"))
        assertEquals(primera, servicio.preguntaDe("NADIE"))
    }

    @Test
    fun `preguntaDe con una cuenta sin pregunta tambien responde un señuelo`() {
        every { repositorio.findByUsuario("antigua") } returns cuenta(usuario = "antigua", pregunta = null, respuesta = null)

        assertEquals(PreguntasSeguridad.senuelo("antigua"), servicio.preguntaDe("antigua"))
    }

    @Test
    fun `verificarRespuesta acepta la respuesta sin importar mayusculas, tildes ni espacios`() {
        every { repositorio.findByUsuario("camila@duocuc.cl") } returns cuenta()

        servicio.verificarRespuesta("camila@duocuc.cl", "  FIRULÁIS ")
    }

    @Test
    fun `verificarRespuesta incorrecta informa los intentos que quedan`() {
        every { repositorio.findByUsuario("camila@duocuc.cl") } returns cuenta()

        val primero = assertThrows<VerificacionFallida> { servicio.verificarRespuesta("camila@duocuc.cl", "otra") }
        val segundo = assertThrows<VerificacionFallida> { servicio.verificarRespuesta("camila@duocuc.cl", "otra") }

        assertEquals(4, primero.intentosRestantes)
        assertEquals(3, segundo.intentosRestantes)
        assertEquals("4", primero.cabeceras["X-Intentos-Restantes"])
    }

    @Test
    fun `un usuario inexistente falla igual que una respuesta incorrecta`() {
        every { repositorio.findByUsuario("nadie") } returns null

        val error = assertThrows<VerificacionFallida> { servicio.verificarRespuesta("nadie", "firulais") }
        assertEquals(4, error.intentosRestantes)
        assertEquals("No pudimos verificar tu identidad", error.message)
    }

    @Test
    fun `tras 5 fallos queda bloqueado 15 minutos, incluso con la respuesta correcta`() {
        every { repositorio.findByUsuario("camila@duocuc.cl") } returns cuenta()
        repeat(4) { assertThrows<VerificacionFallida> { servicio.verificarRespuesta("camila@duocuc.cl", "otra") } }

        val quinto = assertThrows<Bloqueado> { servicio.verificarRespuesta("camila@duocuc.cl", "otra") }
        assertEquals(900, quinto.segundos)
        assertEquals("900", quinto.cabeceras["Retry-After"])
        assertThrows<Bloqueado> { servicio.verificarRespuesta("camila@duocuc.cl", "firulais") }

        ahora += LimiteIntentos.BLOQUEO_MS
        servicio.verificarRespuesta("camila@duocuc.cl", "firulais") // pasado el bloqueo vuelve a funcionar
    }

    @Test
    fun `una respuesta correcta reinicia el contador de fallos`() {
        every { repositorio.findByUsuario("camila@duocuc.cl") } returns cuenta()
        repeat(3) { assertThrows<VerificacionFallida> { servicio.verificarRespuesta("camila@duocuc.cl", "otra") } }

        servicio.verificarRespuesta("camila@duocuc.cl", "firulais")

        val error = assertThrows<VerificacionFallida> { servicio.verificarRespuesta("camila@duocuc.cl", "otra") }
        assertEquals(4, error.intentosRestantes)
    }

    @Test
    fun `restablecer cambia la contraseña con la respuesta correcta`() {
        val existente = cuenta()
        every { repositorio.findByUsuario("camila@duocuc.cl") } returns existente

        servicio.restablecer("camila@duocuc.cl", "Firulais", "Nueva#2027x")

        assertTrue(cifrador.matches("Nueva#2027x", existente.hashContrasena))
    }

    @Test
    fun `restablecer con respuesta incorrecta no cambia la contraseña`() {
        val existente = cuenta()
        every { repositorio.findByUsuario("camila@duocuc.cl") } returns existente

        assertThrows<VerificacionFallida> { servicio.restablecer("camila@duocuc.cl", "otra", "Nueva#2027x") }
        assertTrue(cifrador.matches("Segura#2026", existente.hashContrasena))
    }

    @Test
    fun `restablecer rechaza una contraseña igual a la actual o debil`() {
        val existente = cuenta()
        every { repositorio.findByUsuario("camila@duocuc.cl") } returns existente

        val igual = assertThrows<Conflicto> { servicio.restablecer("camila@duocuc.cl", "firulais", "Segura#2026") }
        assertEquals("La nueva contraseña debe ser distinta de la actual", igual.message)
        assertThrows<SolicitudInvalida> { servicio.restablecer("camila@duocuc.cl", "firulais", "nueva2027x") }
    }

    @Test
    fun `restablecer en una cuenta sin pregunta nunca se verifica`() {
        every { repositorio.findByUsuario("antigua") } returns cuenta(usuario = "antigua", pregunta = null, respuesta = null)

        assertThrows<VerificacionFallida> { servicio.restablecer("antigua", "respuesta-senuelo-electra", "Nueva#2027x") }
    }

    @Test
    fun `configurarPregunta exige la contraseña y guarda la respuesta cifrada`() {
        val antigua = cuenta(pregunta = null, respuesta = null)
        every { repositorio.findByUsuario("camila@duocuc.cl") } returns antigua
        val ciudad = PreguntasSeguridad.CATALOGO[1]

        assertThrows<NoAutorizado> { servicio.configurarPregunta("camila@duocuc.cl", "mala", ciudad, "Talca") }
        assertFalse(antigua.tienePregunta)

        servicio.configurarPregunta("camila@duocuc.cl", "Segura#2026", ciudad, " Talca ")

        assertEquals(ciudad, antigua.preguntaSeguridad)
        assertTrue(cifrador.matches("talca", antigua.hashRespuesta))
    }

    @Test
    fun `configurarPregunta rechaza preguntas fuera del catalogo y respuestas muy cortas`() {
        every { repositorio.findByUsuario("camila@duocuc.cl") } returns cuenta()

        assertThrows<SolicitudInvalida> { servicio.configurarPregunta("camila@duocuc.cl", "Segura#2026", "¿Otra?", "Talca") }
        assertThrows<SolicitudInvalida> { servicio.configurarPregunta("camila@duocuc.cl", "Segura#2026", mascota, " a ") }
    }

    // ---------- cambiar contraseña con sesión ----------

    @Test
    fun `cambiarContrasena exige la contraseña actual correcta`() {
        val existente = cuenta()
        every { repositorio.findByUsuario("camila@duocuc.cl") } returns existente

        assertThrows<NoAutorizado> { servicio.cambiarContrasena("camila@duocuc.cl", "mala", "Nueva#2027x") }
        servicio.cambiarContrasena("camila@duocuc.cl", "Segura#2026", "Nueva#2027x")

        assertTrue(cifrador.matches("Nueva#2027x", existente.hashContrasena))
    }

    @Test
    fun `cambiarContrasena rechaza repetir la actual`() {
        every { repositorio.findByUsuario("camila@duocuc.cl") } returns cuenta()

        assertThrows<Conflicto> { servicio.cambiarContrasena("camila@duocuc.cl", "Segura#2026", "Segura#2026") }
    }

    // ---------- consultas y perfil ----------

    @Test
    fun `buscar lanza NoEncontrado si el usuario no existe`() {
        every { repositorio.findByUsuario("nadie") } returns null

        assertThrows<NoEncontrado> { servicio.buscar("nadie") }
    }

    @Test
    fun `listar devuelve las cuentas en el orden del repositorio`() {
        every { repositorio.findAllByOrderByNombreAsc() } returns listOf(cuenta(nombre = "Ana"), cuenta(nombre = "Beto"))

        assertEquals(listOf("Ana", "Beto"), servicio.listar().map { it.nombre })
    }

    @Test
    fun `actualizarNombre guarda el nombre sin espacios sobrantes`() {
        every { repositorio.findByUsuario("camila@duocuc.cl") } returns cuenta()

        assertEquals("Camila R.", servicio.actualizarNombre("camila@duocuc.cl", "  Camila R. ").nombre)
    }

    @Test
    fun `actualizarAvatar reemplaza colores y foto`() {
        every { repositorio.findByUsuario("camila@duocuc.cl") } returns cuenta()

        val actualizado = servicio.actualizarAvatar("camila@duocuc.cl", AvatarDto("#FFFFFF", "#0033A0", "http://foto"))

        assertEquals("#FFFFFF", actualizado.avatarColor)
        assertEquals("#0033A0", actualizado.avatarFondo)
        assertEquals("http://foto", actualizado.avatarFoto)
    }

    @Test
    fun `actualizarRol cambia el rol y rechaza claves desconocidas`() {
        every { repositorio.findByUsuario("camila@duocuc.cl") } returns cuenta()

        assertEquals(Rol.ADMINISTRADOR, servicio.actualizarRol("camila@duocuc.cl", "admin").rol)
        assertThrows<SolicitudInvalida> { servicio.actualizarRol("camila@duocuc.cl", "root") }
    }

    // ---------- reglas de apoyo ----------

    @Test
    fun `ReglasContrasena pide largo, mayuscula, minuscula, numero y caracter especial`() {
        assertEquals("La contraseña debe tener entre 8 y 20 caracteres", ReglasContrasena.error("Ab#1"))
        assertEquals("La contraseña debe incluir al menos una letra minúscula", ReglasContrasena.error("SEGURA#2026"))
        assertEquals("La contraseña debe incluir al menos un número", ReglasContrasena.error("Segura#Clave"))
        assertEquals("La contraseña debe incluir al menos un carácter especial", ReglasContrasena.error("Segura2026"))
        assertNull(ReglasContrasena.error("Segura#2026"))
    }

    @Test
    fun `LimiteIntentos comparte el contador sin distinguir mayusculas y redondea los segundos hacia arriba`() {
        repeat(LimiteIntentos.MAX_INTENTOS) { limite.registrarFallo(if (it % 2 == 0) "Camila" else " camila ") }

        assertEquals(900, limite.segundosBloqueo("CAMILA"))
        ahora += 899_500
        assertEquals(1, limite.segundosBloqueo("camila"))
        ahora += 500
        assertEquals(0, limite.segundosBloqueo("camila"))
        assertEquals(4, limite.registrarFallo("camila")) // bloqueo vencido: el contador parte de cero
    }
}
