package com.electra.protocolos.client;

import com.electra.protocolos.exception.NoEncontrado;
import com.electra.protocolos.exception.ServicioNoDisponible;
import com.electra.protocolos.model.Alcance;
import feign.FeignException;
import java.util.List;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;

/**
 * Envuelve las llamadas Feign y traduce sus fallas a errores de este servicio:
 * un 404 allá significa "no existe"; cualquier otra falla (caído, sin instancias, tiempo agotado) es 503.
 */
@Component
public class ServiciosRemotos {

    private final UsuariosClient usuarios;
    private final PruebasClient pruebas;

    public ServiciosRemotos(UsuariosClient usuarios, PruebasClient pruebas) {
        this.usuarios = usuarios;
        this.pruebas = pruebas;
    }

    public UsuarioRemoto usuario(String login) {
        String limpio = login.trim();
        return llamar("usuarios-service", "No existe el usuario " + limpio, () -> usuarios.obtener(limpio));
    }

    public Alcance alcanceDe(String login) {
        UsuarioRemoto cuenta = usuario(login);
        return new Alcance(cuenta.usuario(), cuenta.veRegistrosDeTodos(), cuenta.creadaEn());
    }

    /** Pruebas del equipo que puede ver el usuario (pruebas-service aplica su propio alcance). */
    public List<PruebaRemota> pruebasDe(String login, String equipo) {
        String limpio = login.trim();
        return llamar("pruebas-service", "No existe el usuario " + limpio, () -> pruebas.listar(limpio, equipo));
    }

    private static <T> T llamar(String servicio, String siNoExiste, Supplier<T> llamada) {
        try {
            return llamada.get();
        } catch (FeignException e) {
            if (e.status() == 404) {
                throw new NoEncontrado(siNoExiste);
            }
            throw new ServicioNoDisponible(servicio + " no está disponible; intente nuevamente");
        }
    }
}
