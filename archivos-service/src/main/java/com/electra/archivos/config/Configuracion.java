package com.electra.archivos.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class Configuracion {

    @Bean
    public OpenAPI openApi() {
        return new OpenAPI().info(new Info()
                .title("Electra - archivos-service")
                .version("1.0")
                .description("Fotos de evidencia y de perfil: se suben, se descargan por su ruta y se eliminan."));
    }
}
