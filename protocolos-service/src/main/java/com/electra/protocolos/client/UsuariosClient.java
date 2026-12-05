package com.electra.protocolos.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** Cliente Feign hacia usuarios-service: se busca por su nombre en Eureka, sin IP ni puerto. */
@FeignClient(name = "usuarios-service")
public interface UsuariosClient {

    @GetMapping("/api/usuarios/{usuario}")
    UsuarioRemoto obtener(@PathVariable("usuario") String usuario);
}
