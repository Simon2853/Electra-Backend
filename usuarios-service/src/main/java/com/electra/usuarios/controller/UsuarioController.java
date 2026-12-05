package com.electra.usuarios.controller;

import com.electra.usuarios.dto.AvatarDto;
import com.electra.usuarios.dto.CambiarContrasenaRequest;
import com.electra.usuarios.dto.NombreRequest;
import com.electra.usuarios.dto.PreguntaSeguridadRequest;
import com.electra.usuarios.dto.RolRequest;
import com.electra.usuarios.dto.UsuarioResponse;
import com.electra.usuarios.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Consulta y edición de cuentas. {usuario} es el login de la cuenta. pruebas-service y
 * protocolos-service usan GET /api/usuarios/{usuario} (con Feign) para comprobar que el creador existe.
 */
@Tag(name = "Usuarios")
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService servicio;

    public UsuarioController(UsuarioService servicio) {
        this.servicio = servicio;
    }

    @Operation(summary = "Listar todas las cuentas ordenadas por nombre")
    @GetMapping
    public List<UsuarioResponse> listar() {
        return servicio.listar().stream().map(UsuarioResponse::de).toList();
    }

    @Operation(summary = "Obtener una cuenta")
    @ApiResponse(responseCode = "200", description = "Cuenta encontrada")
    @ApiResponse(responseCode = "404", description = "El usuario no existe")
    @GetMapping("/{usuario}")
    public UsuarioResponse obtener(@PathVariable String usuario) {
        return UsuarioResponse.de(servicio.buscar(usuario));
    }

    @Operation(summary = "Cambiar el nombre visible")
    @ApiResponse(responseCode = "404", description = "El usuario no existe")
    @PutMapping("/{usuario}/nombre")
    public UsuarioResponse actualizarNombre(@PathVariable String usuario, @Valid @RequestBody NombreRequest datos) {
        return UsuarioResponse.de(servicio.actualizarNombre(usuario, datos.nombre()));
    }

    @Operation(summary = "Cambiar la contraseña conociendo la actual")
    @ApiResponse(responseCode = "204", description = "Contraseña cambiada")
    @ApiResponse(responseCode = "400", description = "La contraseña nueva no cumple las reglas")
    @ApiResponse(responseCode = "401", description = "La contraseña actual no es correcta")
    @ApiResponse(responseCode = "409", description = "La contraseña nueva es igual a la actual")
    @PutMapping("/{usuario}/contrasena")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cambiarContrasena(@PathVariable String usuario, @Valid @RequestBody CambiarContrasenaRequest datos) {
        servicio.cambiarContrasena(usuario, datos.actual(), datos.nueva());
    }

    @Operation(summary = "Definir o cambiar la pregunta de seguridad", description = "Requiere la contraseña actual.")
    @ApiResponse(responseCode = "204", description = "Pregunta guardada")
    @ApiResponse(responseCode = "400", description = "Pregunta fuera del catálogo o respuesta muy corta")
    @ApiResponse(responseCode = "401", description = "La contraseña no es correcta")
    @PutMapping("/{usuario}/pregunta")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void configurarPregunta(@PathVariable String usuario, @Valid @RequestBody PreguntaSeguridadRequest datos) {
        servicio.configurarPregunta(usuario, datos.contrasena(), datos.pregunta(), datos.respuesta());
    }

    @Operation(summary = "Cambiar el avatar (colores y foto de perfil)")
    @PutMapping("/{usuario}/avatar")
    public UsuarioResponse actualizarAvatar(@PathVariable String usuario, @Valid @RequestBody AvatarDto avatar) {
        return UsuarioResponse.de(servicio.actualizarAvatar(usuario, avatar));
    }

    @Operation(summary = "Cambiar el rol", description = "Solo un administrador, y nunca sobre su propia cuenta.")
    @ApiResponse(responseCode = "400", description = "Rol desconocido o falta el solicitante")
    @ApiResponse(responseCode = "403", description = "El solicitante no es administrador")
    @ApiResponse(responseCode = "409", description = "El administrador intentó cambiar su propio rol")
    @PutMapping("/{usuario}/rol")
    public UsuarioResponse actualizarRol(@PathVariable String usuario, @Valid @RequestBody RolRequest datos) {
        return UsuarioResponse.de(servicio.actualizarRol(usuario, datos.rol(), datos.solicitante()));
    }
}
