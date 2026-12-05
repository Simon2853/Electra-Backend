package com.electra.pruebas.client;

import com.electra.pruebas.exception.NoEncontrado;
import com.electra.pruebas.exception.ServicioNoDisponible;
import com.electra.pruebas.model.Alcance;
import feign.FeignException;
import org.springframework.stereotype.Component;

/**
 * Envuelve las llamadas Feign a usuarios-service y traduce sus fallas a errores de este servicio:
 * - 404 allá  -> el usuario no existe (NoEncontrado);
 * - cualquier otra falla (caído, sin instancias en Eureka, tiempo agotado) -> 503.
 */
@Component
public class ServicioUsuarios {

    private final UsuariosClient cliente;

    public ServicioUsuarios(UsuariosClient cliente) {
        this.cliente = cliente;
    }

    public UsuarioRemoto obtener(String usuario) {
        String login = usuario.trim();
        try {
            return cliente.obtener(login);
        } catch (FeignException e) {
            if (e.status() == 404) {
                throw new NoEncontrado("No existe el usuario " + login);
            }
            throw new ServicioNoDisponible("usuarios-service no está disponible; intente nuevamente");
        }
    }

    /** Alcance de quien consulta, según su rol y la fecha de creación de su cuenta. */
    public Alcance alcanceDe(String usuario) {
        UsuarioRemoto cuenta = obtener(usuario);
        return new Alcance(cuenta.usuario(), cuenta.veRegistrosDeTodos(), cuenta.creadaEn());
    }
}
