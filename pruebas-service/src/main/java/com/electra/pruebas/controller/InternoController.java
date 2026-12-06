package com.electra.pruebas.controller;

import com.electra.pruebas.dto.RenombreRequest;
import com.electra.pruebas.dto.RenombreResponse;
import com.electra.pruebas.service.PruebaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints que solo usan otros microservicios. Están fuera de /api, así que el API Gateway no los
 * publica: la app no puede llamarlos, solo usuarios-service (por Eureka).
 */
@Tag(name = "Interno", description = "Solo para otros microservicios; el API Gateway no lo publica")
@RestController
@RequestMapping("/interno/usuarios")
public class InternoController {

    private final PruebaService servicio;

    public InternoController(PruebaService servicio) {
        this.servicio = servicio;
    }

    @Operation(summary = "Cambiar el login de un usuario en sus pruebas",
            description = "Lo llama usuarios-service cuando un administrador cambia el nombre de usuario de una cuenta.")
    @PutMapping("/{anterior}")
    public RenombreResponse renombrar(@PathVariable String anterior, @Valid @RequestBody RenombreRequest datos) {
        return new RenombreResponse(servicio.renombrarUsuario(anterior, datos.nuevo()));
    }
}
