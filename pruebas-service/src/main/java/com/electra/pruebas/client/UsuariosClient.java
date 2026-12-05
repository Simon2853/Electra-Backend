package com.electra.pruebas.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Cliente Feign: Spring genera la implementación de esta interfaz. "usuarios-service" es el nombre
 * con que ese servicio se registra en Eureka, así que no se escribe ninguna IP ni puerto.
 */
@FeignClient(name = "usuarios-service")
public interface UsuariosClient {

    @GetMapping("/api/usuarios/{usuario}")
    UsuarioRemoto obtener(@PathVariable("usuario") String usuario);
}
