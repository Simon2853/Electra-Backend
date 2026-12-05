package com.electra.usuarios.config;

import com.electra.usuarios.model.Rol;
import com.electra.usuarios.model.Usuario;
import com.electra.usuarios.repository.UsuarioRepository;
import com.electra.usuarios.service.ReglasContrasena;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Como nadie puede registrarse como administrador, el primero lo crea el propio servicio al arrancar,
 * solo si todavía no existe ninguno. Después, ese administrador asigna los roles desde la app.
 *
 * Los datos salen de electra.admin-inicial.* (application.yml) y se pueden cambiar con las variables
 * de entorno ELECTRA_ADMIN_USUARIO y ELECTRA_ADMIN_CONTRASENA sin tocar el código.
 */
@Component
public class AdminInicial implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInicial.class);

    private final UsuarioRepository repositorio;
    private final PasswordEncoder cifrador;
    private final String usuario;
    private final String nombre;
    private final String contrasena;

    public AdminInicial(
            UsuarioRepository repositorio,
            PasswordEncoder cifrador,
            @Value("${electra.admin-inicial.usuario}") String usuario,
            @Value("${electra.admin-inicial.nombre}") String nombre,
            @Value("${electra.admin-inicial.contrasena}") String contrasena) {
        this.repositorio = repositorio;
        this.cifrador = cifrador;
        this.usuario = usuario.trim();
        this.nombre = nombre.trim();
        this.contrasena = contrasena;
    }

    @Override
    public void run(ApplicationArguments args) {
        crearSiFalta();
    }

    /** Devuelve true si tuvo que crear la cuenta. */
    public boolean crearSiFalta() {
        if (repositorio.existsByRol(Rol.ADMINISTRADOR)) {
            return false;
        }
        // Si ya hay una cuenta con ese login (p. ej. creada como técnico), se respeta y no se toca.
        if (repositorio.existsByUsuario(usuario)) {
            log.warn("No hay administrador y el login {} ya está ocupado: asigne el rol desde la base de datos", usuario);
            return false;
        }
        ReglasContrasena.exigir(contrasena);
        repositorio.save(new Usuario(usuario, nombre, cifrador.encode(contrasena), Rol.ADMINISTRADOR));
        log.info("Administrador inicial creado: {} (cambie su contraseña desde la app)", usuario);
        return true;
    }
}
