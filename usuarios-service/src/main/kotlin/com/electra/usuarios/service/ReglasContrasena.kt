package com.electra.usuarios.service

import com.electra.usuarios.exception.SolicitudInvalida

/**
 * Las mismas reglas de fortaleza que valida la app (Validaciones.contrasenaRegistro). Se repiten
 * aquí porque el servidor no puede confiar en que cada cliente las haya revisado.
 * El largo (8 a 20) ya lo valida @Size en los DTO.
 */
object ReglasContrasena {

    fun error(contrasena: String): String? = when {
        contrasena.length !in 8..20 -> "La contraseña debe tener entre 8 y 20 caracteres"
        contrasena.none { it.isUpperCase() } -> "La contraseña debe incluir al menos una letra mayúscula"
        contrasena.none { it.isLowerCase() } -> "La contraseña debe incluir al menos una letra minúscula"
        contrasena.none { it.isDigit() } -> "La contraseña debe incluir al menos un número"
        contrasena.all { it.isLetterOrDigit() } -> "La contraseña debe incluir al menos un carácter especial"
        else -> null
    }

    fun exigir(contrasena: String) {
        error(contrasena)?.let { throw SolicitudInvalida(it) }
    }
}
