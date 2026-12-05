package com.electra.usuarios.model;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

/**
 * Preguntas de seguridad que se pueden elegir al crear la cuenta. La app tiene la misma lista
 * (model/PreguntasSeguridad.kt): si se agrega una pregunta, hay que agregarla en los dos lados.
 */
public final class PreguntasSeguridad {

    public static final List<String> CATALOGO = List.of(
            "¿Cuál fue el nombre de tu primera mascota?",
            "¿En qué ciudad nació tu madre?",
            "¿Cómo se llamaba tu escuela básica?",
            "¿Cuál fue tu primer trabajo?",
            "¿Cuál es el segundo nombre de tu padre?",
            "¿Cómo se llamaba tu mejor amigo de la infancia?");

    private PreguntasSeguridad() {
    }

    public static boolean esValida(String pregunta) {
        return pregunta != null && CATALOGO.contains(pregunta.trim());
    }

    /**
     * Pregunta que se muestra cuando el usuario no existe o aún no configuró la suya. Siempre es la
     * misma para el mismo login, así quien prueba nombres de usuario no puede distinguir cuáles existen.
     */
    public static String senuelo(String usuario) {
        int indice = Math.floorMod(usuario.trim().toLowerCase(Locale.ROOT).hashCode(), CATALOGO.size());
        return CATALOGO.get(indice);
    }

    /** "  Firulais " y "firuláis" se consideran la misma respuesta: sin mayúsculas, tildes ni espacios extra. */
    public static String normalizar(String respuesta) {
        return Normalizer.normalize(respuesta.trim().toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replaceAll("\\s+", " ");
    }
}
