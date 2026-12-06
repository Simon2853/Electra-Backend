package com.electra.usuarios.client;

import org.springframework.cloud.openfeign.FeignClient;

/** Cliente Feign de protocolos-service (por su nombre en Eureka): actualiza el login en sus protocolos creados o formalizados. */
@FeignClient(name = "protocolos-service")
public interface ProtocolosClient extends RegistrosDeUsuario {

    @Override
    default String servicio() {
        return "protocolos-service";
    }
}
