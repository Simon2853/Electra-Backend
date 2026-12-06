package com.electra.usuarios.controller;

import com.electra.usuarios.dto.CuentaRequest;
import com.electra.usuarios.dto.UsuarioResponse;
import com.electra.usuarios.service.GestionCuentas;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Usuarios")
@RestController
@RequestMapping("/api/usuarios")
public class CuentaController {

    private final GestionCuentas cuentas;

    public CuentaController(GestionCuentas cuentas) {
        this.cuentas = cuentas;
    }

    @Operation(summary = "Modificar una cuenta (administrador)",
            description = "Cambia el usuario con que inicia sesión, el nombre y, si se envía, la contraseña. "
                    + "Las pruebas, protocolos y fotos de la cuenta pasan al usuario nuevo.")
    @ApiResponse(responseCode = "400", description = "Datos inválidos o contraseña que no cumple las reglas")
    @ApiResponse(responseCode = "403", description = "El solicitante no es administrador")
    @ApiResponse(responseCode = "404", description = "La cuenta no existe")
    @ApiResponse(responseCode = "409", description = "El usuario nuevo ya está ocupado")
    @ApiResponse(responseCode = "503", description = "Otro microservicio no respondió; no se cambió nada")
    @PutMapping("/{usuario}/cuenta")
    public UsuarioResponse actualizarCuenta(@PathVariable String usuario, @Valid @RequestBody CuentaRequest datos) {
        return UsuarioResponse.de(cuentas.actualizarCuenta(
                usuario, datos.usuario(), datos.nombre(), datos.contrasena(), datos.solicitante()));
    }
}
