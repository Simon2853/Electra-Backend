package com.electra.usuarios.client;

import org.springframework.cloud.openfeign.FeignClient;

/** Cliente Feign de pruebas-service (por su nombre en Eureka): actualiza el login en sus pruebas registradas. */
@FeignClient(name = "pruebas-service")
public interface PruebasClient extends RegistrosDeUsuario {

    @Override
    default String servicio() {
        return "pruebas-service";
    }
}
