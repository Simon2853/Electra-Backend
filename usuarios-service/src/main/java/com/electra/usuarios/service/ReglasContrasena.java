package com.electra.usuarios.service;

import com.electra.usuarios.exception.SolicitudInvalida;

/**
 * Las mismas reglas de fortaleza que valida la app (Validaciones.contrasenaRegistro). Se repiten
 * aquí porque el servidor no puede confiar en que cada cliente las haya revisado.
 * El largo (8 a 20) ya lo valida @Size en los DTO.
 */
public final class ReglasContrasena {

    private ReglasContrasena() {
    }

    /** El problema de la contraseña, o null si cumple todas las reglas. */
    public static String error(String contrasena) {
        if (contrasena.length() < 8 || contrasena.length() > 20) {
            return "La contraseña debe tener entre 8 y 20 caracteres";
        }
        if (contrasena.chars().noneMatch(Character::isUpperCase)) {
            return "La contraseña debe incluir al menos una letra mayúscula";
        }
        if (contrasena.chars().noneMatch(Character::isLowerCase)) {
            return "La contraseña debe incluir al menos una letra minúscula";
        }
        if (contrasena.chars().noneMatch(Character::isDigit)) {
            return "La contraseña debe incluir al menos un número";
        }
        if (contrasena.chars().allMatch(Character::isLetterOrDigit)) {
            return "La contraseña debe incluir al menos un carácter especial";
        }
        return null;
    }

    public static void exigir(String contrasena) {
        String error = error(contrasena);
        if (error != null) {
            throw new SolicitudInvalida(error);
        }
    }
}
