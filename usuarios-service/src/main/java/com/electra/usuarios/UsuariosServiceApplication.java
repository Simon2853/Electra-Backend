package com.electra.usuarios;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/** @EnableFeignClients activa los clientes Feign (ver client/RegistrosDeUsuario). */
@SpringBootApplication
@EnableFeignClients
public class UsuariosServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(UsuariosServiceApplication.class, args);
	}
}
