package com.electra.protocolos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/** @EnableFeignClients activa los clientes Feign (ver el paquete client). */
@EnableFeignClients
@SpringBootApplication
public class ProtocolosServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(ProtocolosServiceApplication.class, args);
	}
}
