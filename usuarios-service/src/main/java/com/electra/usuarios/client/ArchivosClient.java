package com.electra.usuarios.client;

import org.springframework.cloud.openfeign.FeignClient;

/** Cliente Feign de archivos-service (por su nombre en Eureka): actualiza el login en sus fotos subidas. */
@FeignClient(name = "archivos-service")
public interface ArchivosClient extends RegistrosDeUsuario {

    @Override
    default String servicio() {
        return "archivos-service";
    }
}
