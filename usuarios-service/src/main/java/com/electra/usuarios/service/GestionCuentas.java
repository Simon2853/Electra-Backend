package com.electra.usuarios.service;

import com.electra.usuarios.client.Renombre;
import com.electra.usuarios.client.RegistrosDeUsuario;
import com.electra.usuarios.exception.Conflicto;
import com.electra.usuarios.exception.NoEncontrado;
import com.electra.usuarios.exception.Prohibido;
import com.electra.usuarios.exception.ServicioNoDisponible;
import com.electra.usuarios.exception.SolicitudInvalida;
import com.electra.usuarios.model.Rol;
import com.electra.usuarios.model.Usuario;
import com.electra.usuarios.repository.UsuarioRepository;
import feign.FeignException;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lo que un administrador cambia en la cuenta de otra persona (o en la suya): login, nombre y
 * contraseña. Después, esa persona inicia sesión con los datos nuevos.
 *
 * El login también está guardado en los otros microservicios (quién creó cada prueba, protocolo o
 * foto). Si cambia, primero se avisa a cada uno; si alguno no responde, se deshace lo ya cambiado y
 * no se modifica la cuenta, para que ningún registro quede sin dueño.
 */
@Service
@Transactional
public class GestionCuentas {

    private static final Logger log = LoggerFactory.getLogger(GestionCuentas.class);

    private final UsuarioRepository repositorio;
    private final PasswordEncoder cifrador;
    private final List<RegistrosDeUsuario> servicios;

    public GestionCuentas(UsuarioRepository repositorio, PasswordEncoder cifrador, List<RegistrosDeUsuario> servicios) {
        this.repositorio = repositorio;
        this.cifrador = cifrador;
        this.servicios = servicios;
    }

    /** Correo completo: nombre, una @, dominio y terminación de 2 a 6 letras (admin@demo.cl). */
    static final Pattern CORREO = Pattern.compile("^[a-z0-9._-]+@[a-z0-9-]+(\\.[a-z0-9-]+)*\\.[a-z]{2,6}$");

    public Usuario actualizarCuenta(String usuario, String nuevoUsuario, String nombre, String contrasena, String solicitante) {
        exigirAdministrador(solicitante);
        Usuario cuenta = repositorio.findByUsuario(usuario.trim())
                .orElseThrow(() -> new NoEncontrado("No existe el usuario " + usuario.trim()));

        String anterior = cuenta.getUsuario();
        // En minúsculas: "Tec@Demo.cl" y "tec@demo.cl" son la misma cuenta (MySQL no distingue mayúsculas).
        String login = nuevoUsuario.trim().toLowerCase(Locale.ROOT);
        boolean cambiaLogin = !login.equals(anterior);
        if (cambiaLogin && !CORREO.matcher(login).matches()) {
            throw new SolicitudInvalida("El usuario nuevo debe ser un correo válido, por ejemplo admin@demo.cl");
        }
        if (cambiaLogin && repositorio.existsByUsuario(login)) {
            throw new Conflicto("Ya existe una cuenta con el usuario " + login);
        }
        boolean cambiaContrasena = contrasena != null && !contrasena.isBlank();
        if (cambiaContrasena) {
            ReglasContrasena.exigir(contrasena);
        }

        // Todo validado: recién ahora se toca algo.
        if (cambiaLogin) {
            moverRegistros(anterior, login);
            cuenta.setUsuario(login);
        }
        cuenta.setNombre(nombre.trim());
        if (cambiaContrasena) {
            cuenta.setHashContrasena(cifrador.encode(contrasena));
        }
        return cuenta;
    }

    /** Quien no existe se trata igual que quien no es administrador. */
    private void exigirAdministrador(String solicitante) {
        boolean esAdmin = repositorio.findByUsuario(solicitante.trim())
                .map(cuenta -> cuenta.getRol() == Rol.ADMINISTRADOR)
                .orElse(false);
        if (!esAdmin) {
            throw new Prohibido("Solo un administrador puede modificar cuentas de otros usuarios");
        }
    }

    private void moverRegistros(String anterior, String nuevo) {
        List<RegistrosDeUsuario> hechos = new ArrayList<>();
        for (RegistrosDeUsuario servicio : servicios) {
            try {
                servicio.renombrar(anterior, new Renombre(nuevo));
                hechos.add(servicio);
            } catch (FeignException e) {
                log.warn("{} no pudo cambiar {} por {}: {}", servicio.servicio(), anterior, nuevo, e.getMessage());
                deshacer(hechos, nuevo, anterior);
                throw new ServicioNoDisponible(servicio.servicio()
                        + " no está disponible: no se cambió el usuario. Inténtalo de nuevo.");
            }
        }
    }

    /** Devuelve el login anterior en los servicios que ya habían cambiado (en orden inverso). */
    private void deshacer(List<RegistrosDeUsuario> hechos, String nuevo, String anterior) {
        for (int i = hechos.size() - 1; i >= 0; i--) {
            RegistrosDeUsuario servicio = hechos.get(i);
            try {
                servicio.renombrar(nuevo, new Renombre(anterior));
            } catch (FeignException e) {
                log.error("No se pudo deshacer el cambio de {} a {} en {}", anterior, nuevo, servicio.servicio(), e);
            }
        }
    }
}
