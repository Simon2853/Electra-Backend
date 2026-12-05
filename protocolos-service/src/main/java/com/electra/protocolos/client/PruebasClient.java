package com.electra.protocolos.client;

import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Cliente Feign hacia pruebas-service: entrega las pruebas del equipo de un protocolo. */
@FeignClient(name = "pruebas-service")
public interface PruebasClient {

    @GetMapping("/api/pruebas")
    List<PruebaRemota> listar(@RequestParam("usuario") String usuario, @RequestParam("equipo") String equipo);
}
