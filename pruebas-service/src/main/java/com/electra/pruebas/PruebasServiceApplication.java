package com.electra.pruebas;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/** @EnableFeignClients activa los clientes Feign (ver client/UsuariosClient). */
@EnableFeignClients
@SpringBootApplication
public class PruebasServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(PruebasServiceApplication.class, args);
	}
}
