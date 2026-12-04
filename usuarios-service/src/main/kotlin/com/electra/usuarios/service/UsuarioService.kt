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
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * Reglas de negocio de las cuentas. El controlador solo traduce HTTP; todo lo que decide
 * (si un usuario existe, si la contraseña coincide, qué rol es válido) vive aquí.
 * El login se compara sin espacios al inicio ni al final, igual que en la app.
 */
@Service
@Transactional
class UsuarioService(
    private val repositorio: UsuarioRepository,
    private val cifrador: PasswordEncoder,
    private val limite: LimiteIntentos,
    private val reloj: () -> Long = System::currentTimeMillis
) {

    /**
     * Hash de una respuesta que nadie conoce. Cuando el usuario no existe se compara contra él,
     * así la respuesta tarda lo mismo que con una cuenta real y no delata qué logins existen.
     */
    private val hashSenuelo: String by lazy { cifrador.encode("respuesta-senuelo-electra")!! }

    fun registrar(datos: RegistroRequest): Usuario {
        val login = datos.usuario.trim()
        if (repositorio.existsByUsuario(login)) throw Conflicto("Ya existe una cuenta con el usuario $login")
        val rol = if (datos.rol.isNullOrBlank()) Rol.POR_DEFECTO else rolValido(datos.rol)
        ReglasContrasena.exigir(datos.contrasena)
        return repositorio.save(
            Usuario(
                usuario = login,
                nombre = datos.nombre.trim(),
                hashContrasena = cifrador.encode(datos.contrasena)!!,
                rol = rol,
                creadaEn = reloj(),
                preguntaSeguridad = preguntaValida(datos.pregunta),
                hashRespuesta = cifrarRespuesta(datos.respuesta)
            )
        )
    }

    /** Mismo mensaje si no existe o si la contraseña no coincide: así no se revela qué cuentas existen. */
    @Transactional(readOnly = true)
    fun iniciarSesion(usuario: String, contrasena: String): Usuario {
        val cuenta = repositorio.findByUsuario(usuario.trim())
        if (cuenta == null || !cifrador.matches(contrasena, cuenta.hashContrasena)) {
            throw NoAutorizado("Usuario o contraseña incorrectos")
        }
        return cuenta
    }

    // ---------------------------------------------------------------- recuperar contraseña

    /**
     * Paso 1: la pregunta de la cuenta. Si el usuario no existe o no tiene pregunta se devuelve una
     * pregunta señuelo (siempre la misma para ese login), en vez de un 404 que revelaría la cuenta.
     */
    @Transactional(readOnly = true)
    fun preguntaDe(usuario: String): String {
        val cuenta = repositorio.findByUsuario(usuario.trim())
        return cuenta?.preguntaSeguridad?.takeIf { cuenta.tienePregunta } ?: PreguntasSeguridad.senuelo(usuario)
    }

    /** Paso 1: comprueba la respuesta sin cambiar la contraseña. Lanza [VerificacionFallida] o [Bloqueado]. */
    @Transactional(readOnly = true)
    fun verificarRespuesta(usuario: String, respuesta: String) {
        comprobarIdentidad(usuario, respuesta)
    }

    /** Paso 2: vuelve a comprobar la respuesta y cambia la contraseña. */
    fun restablecer(usuario: String, respuesta: String, nueva: String) {
        val cuenta = comprobarIdentidad(usuario, respuesta)
        ReglasContrasena.exigir(nueva)
        if (cifrador.matches(nueva, cuenta.hashContrasena)) {
            throw Conflicto("La nueva contraseña debe ser distinta de la actual")
        }
        cuenta.hashContrasena = cifrador.encode(nueva)!!
    }

    /**
     * Mismo resultado si el usuario no existe, si no tiene pregunta o si la respuesta es incorrecta:
     * un fallo más en el contador de ese login. Tras 5 fallos seguidos, el login queda bloqueado 15 minutos.
     */
    private fun comprobarIdentidad(usuario: String, respuesta: String): Usuario {
        val login = usuario.trim()
        limite.segundosBloqueo(login).takeIf { it > 0 }?.let { throw Bloqueado(it) }

        val cuenta = repositorio.findByUsuario(login)
        val hash = cuenta?.hashRespuesta?.takeIf { cuenta.tienePregunta }
        val correcta = cifrador.matches(PreguntasSeguridad.normalizar(respuesta), hash ?: hashSenuelo) && hash != null

        if (!correcta) {
            val restantes = limite.registrarFallo(login)
            if (restantes == 0) throw Bloqueado(limite.segundosBloqueo(login))
            throw VerificacionFallida(restantes)
        }
        limite.reiniciar(login)
        return cuenta!!
    }

    /** Definir o cambiar la pregunta desde el perfil; pide la contraseña para que nadie más pueda hacerlo. */
    fun configurarPregunta(usuario: String, contrasena: String, pregunta: String, respuesta: String) {
        val cuenta = buscar(usuario)
        if (!cifrador.matches(contrasena, cuenta.hashContrasena)) throw NoAutorizado("La contraseña no es correcta")
        cuenta.preguntaSeguridad = preguntaValida(pregunta)
        cuenta.hashRespuesta = cifrarRespuesta(respuesta)
    }

    // ---------------------------------------------------------------- contraseña con sesión

    fun cambiarContrasena(usuario: String, actual: String, nueva: String) {
        val cuenta = buscar(usuario)
        if (!cifrador.matches(actual, cuenta.hashContrasena)) throw NoAutorizado("La contraseña actual no es correcta")
        ReglasContrasena.exigir(nueva)
        if (actual == nueva) throw Conflicto("La nueva contraseña debe ser distinta de la actual")
        cuenta.hashContrasena = cifrador.encode(nueva)!!
    }

    // ---------------------------------------------------------------- consultas y perfil

    @Transactional(readOnly = true)
    fun buscar(usuario: String): Usuario =
        repositorio.findByUsuario(usuario.trim()) ?: throw NoEncontrado("No existe el usuario ${usuario.trim()}")

    @Transactional(readOnly = true)
    fun listar(): List<Usuario> = repositorio.findAllByOrderByNombreAsc()

    fun actualizarNombre(usuario: String, nombre: String): Usuario =
        buscar(usuario).apply { this.nombre = nombre.trim() }

    fun actualizarAvatar(usuario: String, avatar: AvatarDto): Usuario =
        buscar(usuario).apply {
            avatarColor = avatar.color
            avatarFondo = avatar.fondo
            avatarFoto = avatar.foto
        }

    fun actualizarRol(usuario: String, clave: String): Usuario {
        val rol = rolValido(clave)
        return buscar(usuario).apply { this.rol = rol }
    }

    private fun rolValido(clave: String): Rol =
        Rol.desdeClave(clave.trim()) ?: throw SolicitudInvalida("Rol desconocido: $clave (use tecnico, supervisor o admin)")

    private fun preguntaValida(pregunta: String): String {
        if (!PreguntasSeguridad.esValida(pregunta)) throw SolicitudInvalida("Elige una de las preguntas de seguridad disponibles")
        return pregunta.trim()
    }

    private fun cifrarRespuesta(respuesta: String): String {
        val normalizada = PreguntasSeguridad.normalizar(respuesta)
        if (normalizada.length < 3) throw SolicitudInvalida("La respuesta debe tener al menos 3 caracteres")
        return cifrador.encode(normalizada)!!
    }
}
