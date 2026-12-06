package com.electra.usuarios.client;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * Un microservicio que guarda registros asociados al login de un usuario (quién creó una prueba, un
 * protocolo o subió una foto). Cuando un administrador cambia el login de una cuenta, cada uno debe
 * actualizar sus registros para que sigan perteneciendo a esa persona.
 *
 * PruebasClient, ProtocolosClient y ArchivosClient heredan este endpoint; Spring inyecta los tres como
 * una lista de RegistrosDeUsuario y GestionCuentas los recorre sin saber cuál es cuál (polimorfismo).
 */
public interface RegistrosDeUsuario {

    /** Nombre del microservicio, para los mensajes de error. */
    String servicio();

    @PutMapping("/interno/usuarios/{anterior}")
    Renombre.Resultado renombrar(@PathVariable("anterior") String anterior, @RequestBody Renombre datos);
}
