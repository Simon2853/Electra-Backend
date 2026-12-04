package com.electra.usuarios.exception

import org.springframework.http.HttpStatus

/**
 * Error de negocio con el código HTTP que le corresponde; lo traduce [ManejadorErrores].
 * [cabeceras] viajan en la respuesta (p. ej. Retry-After), así la app no tiene que leer el cuerpo.
 */
open class ErrorNegocio(
    val estado: HttpStatus,
    mensaje: String,
    val cabeceras: Map<String, String> = emptyMap()
) : RuntimeException(mensaje)

class NoEncontrado(mensaje: String) : ErrorNegocio(HttpStatus.NOT_FOUND, mensaje)
class Conflicto(mensaje: String) : ErrorNegocio(HttpStatus.CONFLICT, mensaje)
class NoAutorizado(mensaje: String) : ErrorNegocio(HttpStatus.UNAUTHORIZED, mensaje)
class SolicitudInvalida(mensaje: String) : ErrorNegocio(HttpStatus.BAD_REQUEST, mensaje)

/** Respuesta de seguridad incorrecta (401). Informa cuántos intentos quedan antes del bloqueo. */
class VerificacionFallida(val intentosRestantes: Int) : ErrorNegocio(
    HttpStatus.UNAUTHORIZED,
    "No pudimos verificar tu identidad",
    mapOf(CABECERA_INTENTOS to intentosRestantes.toString())
)

/** Demasiados intentos fallidos (429). Retry-After indica en cuántos segundos se puede volver a intentar. */
class Bloqueado(val segundos: Long) : ErrorNegocio(
    HttpStatus.TOO_MANY_REQUESTS,
    "Demasiados intentos fallidos. Vuelve a intentarlo en ${(segundos + 59) / 60} minutos",
    mapOf("Retry-After" to segundos.toString())
)

const val CABECERA_INTENTOS = "X-Intentos-Restantes"
