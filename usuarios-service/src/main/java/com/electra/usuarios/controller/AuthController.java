package com.electra.usuarios.controller;

import com.electra.usuarios.dto.LoginRequest;
import com.electra.usuarios.dto.PreguntaRequest;
import com.electra.usuarios.dto.PreguntaResponse;
import com.electra.usuarios.dto.RegistroRequest;
import com.electra.usuarios.dto.RestablecerRequest;
import com.electra.usuarios.dto.UsuarioResponse;
import com.electra.usuarios.dto.VerificarRespuestaRequest;
import com.electra.usuarios.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Acciones previas a tener sesión: crear cuenta, iniciar sesión y recuperar la contraseña.
 *
 * Recuperar la contraseña tiene dos pasos: (1) pedir la pregunta y verificar la respuesta,
 * (2) enviar la contraseña nueva junto con la respuesta. Ninguna respuesta revela si la cuenta existe.
 */
@Tag(name = "Autenticación")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UsuarioService servicio;

    public AuthController(UsuarioService servicio) {
        this.servicio = servicio;
    }

    @Operation(summary = "Crear una cuenta", description = "Incluye la pregunta y la respuesta de seguridad. La cuenta se crea siempre con rol técnico.")
    @ApiResponse(responseCode = "201", description = "Cuenta creada")
    @ApiResponse(responseCode = "400", description = "Datos inválidos, contraseña débil o pregunta desconocida")
    @ApiResponse(responseCode = "409", description = "El usuario ya existe")
    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse registrar(@Valid @RequestBody RegistroRequest datos) {
        return UsuarioResponse.de(servicio.registrar(datos));
    }

    @Operation(summary = "Iniciar sesión", description = "Devuelve los datos de la cuenta, incluido su rol.")
    @ApiResponse(responseCode = "200", description = "Credenciales correctas")
    @ApiResponse(responseCode = "401", description = "Usuario o contraseña incorrectos")
    @PostMapping("/login")
    public UsuarioResponse iniciarSesion(@Valid @RequestBody LoginRequest datos) {
        return UsuarioResponse.de(servicio.iniciarSesion(datos.usuario(), datos.contrasena()));
    }

    @Operation(
            summary = "Recuperación, paso 1: obtener la pregunta de seguridad",
            description = "Si el usuario no existe se responde una pregunta señuelo, para no revelar qué cuentas existen.")
    @ApiResponse(responseCode = "200", description = "Pregunta de la cuenta")
    @PostMapping("/recuperacion/pregunta")
    public PreguntaResponse pregunta(@Valid @RequestBody PreguntaRequest datos) {
        return new PreguntaResponse(servicio.preguntaDe(datos.usuario()));
    }

    @Operation(summary = "Recuperación, paso 1: verificar la respuesta de seguridad")
    @ApiResponse(responseCode = "204", description = "Respuesta correcta")
    @ApiResponse(responseCode = "401", description = "No se pudo verificar; la cabecera X-Intentos-Restantes indica cuántos quedan")
    @ApiResponse(responseCode = "429", description = "Bloqueado por intentos fallidos; Retry-After indica los segundos de espera")
    @PostMapping("/recuperacion/verificar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void verificar(@Valid @RequestBody VerificarRespuestaRequest datos) {
        servicio.verificarRespuesta(datos.usuario(), datos.respuesta());
    }

    @Operation(summary = "Recuperación, paso 2: restablecer la contraseña")
    @ApiResponse(responseCode = "204", description = "Contraseña cambiada")
    @ApiResponse(responseCode = "400", description = "La contraseña nueva no cumple las reglas")
    @ApiResponse(responseCode = "401", description = "No se pudo verificar la respuesta")
    @ApiResponse(responseCode = "409", description = "La contraseña nueva es igual a la actual")
    @ApiResponse(responseCode = "429", description = "Bloqueado por intentos fallidos")
    @PostMapping("/restablecer")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void restablecer(@Valid @RequestBody RestablecerRequest datos) {
        servicio.restablecer(datos.usuario(), datos.respuesta(), datos.nueva());
    }
}
