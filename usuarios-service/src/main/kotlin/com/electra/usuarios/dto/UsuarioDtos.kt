package com.electra.usuarios.dto

import com.electra.usuarios.model.Usuario
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

// Lo que la app envía (Request) y recibe (Response). Las validaciones se revisan antes de llegar
// al servicio; si fallan se responde 400 con el error de cada campo.

data class RegistroRequest(
    @field:NotBlank(message = "El nombre es obligatorio")
    @field:Size(max = 100, message = "El nombre admite hasta 100 caracteres")
    val nombre: String,

    @field:NotBlank(message = "El usuario es obligatorio")
    @field:Size(max = 100, message = "El usuario admite hasta 100 caracteres")
    val usuario: String,

    @field:NotBlank(message = "La contraseña es obligatoria")
    @field:Size(min = 8, max = 20, message = "La contraseña debe tener entre 8 y 20 caracteres")
    val contrasena: String,

    @field:Schema(description = "tecnico, supervisor o admin; si se omite queda como tecnico", example = "tecnico")
    val rol: String? = null,

    @field:Schema(description = "Una de las preguntas del catálogo", example = "¿Cuál fue el nombre de tu primera mascota?")
    @field:NotBlank(message = "La pregunta de seguridad es obligatoria")
    val pregunta: String = "",

    @field:NotBlank(message = "La respuesta de seguridad es obligatoria")
    @field:Size(min = 3, max = 50, message = "La respuesta debe tener entre 3 y 50 caracteres")
    val respuesta: String = ""
)

data class LoginRequest(
    @field:NotBlank(message = "El usuario es obligatorio")
    val usuario: String,

    @field:NotBlank(message = "La contraseña es obligatoria")
    val contrasena: String
)

/** Paso 1 de la recuperación: pedir la pregunta de seguridad de una cuenta. */
data class PreguntaRequest(
    @field:NotBlank(message = "El usuario es obligatorio")
    val usuario: String
)

data class PreguntaResponse(val pregunta: String)

/** Paso 1 de la recuperación: comprobar la respuesta sin cambiar nada todavía. */
data class VerificarRespuestaRequest(
    @field:NotBlank(message = "El usuario es obligatorio")
    val usuario: String,

    @field:NotBlank(message = "La respuesta es obligatoria")
    val respuesta: String
)

/** Paso 2: la respuesta se vuelve a comprobar junto con la contraseña nueva (el servidor no guarda estado entre pasos). */
data class RestablecerRequest(
    @field:NotBlank(message = "El usuario es obligatorio")
    val usuario: String,

    @field:NotBlank(message = "La respuesta es obligatoria")
    val respuesta: String,

    @field:NotBlank(message = "La contraseña nueva es obligatoria")
    @field:Size(min = 8, max = 20, message = "La contraseña debe tener entre 8 y 20 caracteres")
    val nueva: String
)

data class CambiarContrasenaRequest(
    @field:NotBlank(message = "La contraseña actual es obligatoria")
    val actual: String,

    @field:NotBlank(message = "La contraseña nueva es obligatoria")
    @field:Size(min = 8, max = 20, message = "La contraseña debe tener entre 8 y 20 caracteres")
    val nueva: String
)

/** Definir o cambiar la pregunta desde el perfil: exige la contraseña actual. */
data class PreguntaSeguridadRequest(
    @field:NotBlank(message = "La contraseña actual es obligatoria")
    val contrasena: String,

    @field:NotBlank(message = "La pregunta de seguridad es obligatoria")
    val pregunta: String,

    @field:NotBlank(message = "La respuesta de seguridad es obligatoria")
    @field:Size(min = 3, max = 50, message = "La respuesta debe tener entre 3 y 50 caracteres")
    val respuesta: String
)

data class NombreRequest(
    @field:NotBlank(message = "El nombre es obligatorio")
    @field:Size(max = 100, message = "El nombre admite hasta 100 caracteres")
    val nombre: String
)

data class RolRequest(
    @field:Schema(example = "supervisor")
    @field:NotBlank(message = "El rol es obligatorio")
    val rol: String
)

data class AvatarDto(
    @field:Size(max = 20, message = "El color admite hasta 20 caracteres")
    val color: String? = null,

    @field:Size(max = 20, message = "El fondo admite hasta 20 caracteres")
    val fondo: String? = null,

    @field:Schema(description = "URL de la foto entregada por archivos-service")
    @field:Size(max = 500, message = "La URL de la foto admite hasta 500 caracteres")
    val foto: String? = null
)

/** Datos públicos de una cuenta: nunca incluye la contraseña, la respuesta de seguridad ni sus hashes. */
data class UsuarioResponse(
    val id: Long,
    val usuario: String,
    val nombre: String,

    @field:Schema(example = "tecnico")
    val rol: String,

    @field:Schema(description = "true si el rol puede ver pruebas y protocolos de otros usuarios")
    val veRegistrosDeTodos: Boolean,

    val avatar: AvatarDto,

    @field:Schema(description = "Creación de la cuenta en epoch milisegundos")
    val creadaEn: Long,

    @field:Schema(description = "true si la cuenta tiene pregunta de seguridad (sin ella no se puede recuperar la contraseña)")
    val tienePregunta: Boolean
)

fun Usuario.aResponse() = UsuarioResponse(
    id = id ?: 0,
    usuario = usuario,
    nombre = nombre,
    rol = rol.clave,
    veRegistrosDeTodos = rol.veRegistrosDeTodos,
    avatar = AvatarDto(avatarColor, avatarFondo, avatarFoto),
    creadaEn = creadaEn,
    tienePregunta = tienePregunta
)
