package com.electra.pruebas.controller;

import com.electra.pruebas.dto.PruebaRequest;
import com.electra.pruebas.dto.PruebaResponse;
import com.electra.pruebas.service.PruebaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Pruebas eléctricas")
@RestController
@RequestMapping("/api/pruebas")
public class PruebaController {

    private final PruebaService servicio;

    public PruebaController(PruebaService servicio) {
        this.servicio = servicio;
    }

    @Operation(summary = "Registrar una prueba")
    @ApiResponse(responseCode = "201", description = "Prueba registrada")
    @ApiResponse(responseCode = "400", description = "Datos inválidos o el creador no existe")
    @ApiResponse(responseCode = "403", description = "El rol del creador no puede registrar pruebas")
    @ApiResponse(responseCode = "503", description = "usuarios-service no está disponible")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PruebaResponse registrar(@Valid @RequestBody PruebaRequest datos) {
        return PruebaResponse.de(servicio.registrar(datos));
    }

    @Operation(summary = "Listar las pruebas visibles para el usuario", description = "Con equipo, entrega el historial de ese equipo.")
    @ApiResponse(responseCode = "404", description = "El usuario no existe")
    @GetMapping
    public List<PruebaResponse> listar(
            @Parameter(description = "Login de quien consulta", example = "camila@duocuc.cl") @RequestParam String usuario,
            @Parameter(description = "Código de equipo (opcional)", example = "TR-001") @RequestParam(required = false) String equipo) {
        return servicio.listar(usuario, equipo).stream().map(PruebaResponse::de).toList();
    }

    @Operation(summary = "Códigos de los equipos que tienen pruebas visibles para el usuario")
    @GetMapping("/equipos")
    public List<String> equipos(@RequestParam String usuario) {
        return servicio.equiposConRegistros(usuario);
    }

    @Operation(summary = "Obtener una prueba")
    @ApiResponse(responseCode = "404", description = "No existe o el usuario no puede verla")
    @GetMapping("/{id}")
    public PruebaResponse obtener(@PathVariable long id, @RequestParam String usuario) {
        return PruebaResponse.de(servicio.buscar(id, usuario));
    }

    @Operation(summary = "Eliminar una prueba", description = "Solo quien la registró o un administrador.")
    @ApiResponse(responseCode = "204", description = "Prueba eliminada")
    @ApiResponse(responseCode = "403", description = "No tiene permiso para eliminarla")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable long id, @RequestParam String usuario) {
        servicio.eliminar(id, usuario);
    }
}
