package com.electra.usuarios.model

import java.text.Normalizer

/**
 * Preguntas de seguridad que se pueden elegir al crear la cuenta. La app tiene la misma lista
 * (model/PreguntasSeguridad.kt): si se agrega una pregunta, hay que agregarla en los dos lados.
 */
object PreguntasSeguridad {

    val CATALOGO = listOf(
        "¿Cuál fue el nombre de tu primera mascota?",
        "¿En qué ciudad nació tu madre?",
        "¿Cómo se llamaba tu escuela básica?",
        "¿Cuál fue tu primer trabajo?",
        "¿Cuál es el segundo nombre de tu padre?",
        "¿Cómo se llamaba tu mejor amigo de la infancia?"
    )

    fun esValida(pregunta: String): Boolean = pregunta.trim() in CATALOGO

    /**
     * Pregunta que se muestra cuando el usuario no existe o aún no configuró la suya. Siempre es la
     * misma para el mismo login, así quien prueba nombres de usuario no puede distinguir cuáles existen.
     */
    fun senuelo(usuario: String): String =
        CATALOGO[Math.floorMod(usuario.trim().lowercase().hashCode(), CATALOGO.size)]

    /** "  Firulais " y "firuláis" se consideran la misma respuesta: sin mayúsculas, tildes ni espacios extra. */
    fun normalizar(respuesta: String): String =
        Normalizer.normalize(respuesta.trim().lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}"), "")
            .replace(Regex("\\s+"), " ")
}
