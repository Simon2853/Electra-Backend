package com.electra.usuarios.service;

import com.electra.usuarios.dto.AvatarDto;
import com.electra.usuarios.dto.RegistroRequest;
import com.electra.usuarios.exception.Bloqueado;
import com.electra.usuarios.exception.Conflicto;
import com.electra.usuarios.exception.NoAutorizado;
import com.electra.usuarios.exception.NoEncontrado;
import com.electra.usuarios.exception.Prohibido;
import com.electra.usuarios.exception.SolicitudInvalida;
import com.electra.usuarios.exception.VerificacionFallida;
import com.electra.usuarios.model.PreguntasSeguridad;
import com.electra.usuarios.model.Rol;
import com.electra.usuarios.model.Usuario;
import com.electra.usuarios.repository.UsuarioRepository;
import java.util.List;
import java.util.function.LongSupplier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reglas de negocio de las cuentas. El controlador solo traduce HTTP; todo lo que decide
 * (si un usuario existe, si la contraseña coincide, qué rol es válido) vive aquí.
 * El login se compara sin espacios al inicio ni al final, igual que en la app.
 */
@Service
@Transactional
public class UsuarioService {

    private final UsuarioRepository repositorio;
    private final PasswordEncoder cifrador;
    private final LimiteIntentos limite;
    private final LongSupplier reloj;

    /**
     * Hash de una respuesta que nadie conoce. Cuando el usuario no existe se compara contra él,
     * así la respuesta tarda lo mismo que con una cuenta real y no delata qué logins existen.
     */
    private volatile String hashSenuelo;

    @Autowired
    public UsuarioService(UsuarioRepository repositorio, PasswordEncoder cifrador, LimiteIntentos limite) {
        this(repositorio, cifrador, limite, System::currentTimeMillis);
    }

    /** Las pruebas entregan un reloj propio para fijar la fecha de creación. */
    public UsuarioService(UsuarioRepository repositorio, PasswordEncoder cifrador, LimiteIntentos limite,
            LongSupplier reloj) {
        this.repositorio = repositorio;
        this.cifrador = cifrador;
        this.limite = limite;
        this.reloj = reloj;
    }

    /** Crea la cuenta siempre como técnico: el rol no se elige al registrarse (ver {@link #actualizarRol}). */
    public Usuario registrar(RegistroRequest datos) {
        String login = datos.usuario().trim();
        if (repositorio.existsByUsuario(login)) {
            throw new Conflicto("Ya existe una cuenta con el usuario " + login);
        }
        ReglasContrasena.exigir(datos.contrasena());

        Usuario nuevo = new Usuario(login, datos.nombre().trim(), cifrador.encode(datos.contrasena()), Rol.POR_DEFECTO);
        nuevo.setCreadaEn(reloj.getAsLong());
        nuevo.setPreguntaSeguridad(preguntaValida(datos.pregunta()));
        nuevo.setHashRespuesta(cifrarRespuesta(datos.respuesta()));
        return repositorio.save(nuevo);
    }

    /** Mismo mensaje si no existe o si la contraseña no coincide: así no se revela qué cuentas existen. */
    @Transactional(readOnly = true)
    public Usuario iniciarSesion(String usuario, String contrasena) {
        return repositorio.findByUsuario(usuario.trim())
                .filter(cuenta -> cifrador.matches(contrasena, cuenta.getHashContrasena()))
                .orElseThrow(() -> new NoAutorizado("Usuario o contraseña incorrectos"));
    }

    // ---------------------------------------------------------------- recuperar contraseña

    /**
     * Paso 1: la pregunta de la cuenta. Si el usuario no existe o no tiene pregunta se devuelve una
     * pregunta señuelo (siempre la misma para ese login), en vez de un 404 que revelaría la cuenta.
     */
    @Transactional(readOnly = true)
    public String preguntaDe(String usuario) {
        return repositorio.findByUsuario(usuario.trim())
                .filter(Usuario::tienePregunta)
                .map(Usuario::getPreguntaSeguridad)
                .orElseGet(() -> PreguntasSeguridad.senuelo(usuario));
    }

    /** Paso 1: comprueba la respuesta sin cambiar la contraseña. Lanza {@link VerificacionFallida} o {@link Bloqueado}. */
    @Transactional(readOnly = true)
    public void verificarRespuesta(String usuario, String respuesta) {
        comprobarIdentidad(usuario, respuesta);
    }

    /** Paso 2: vuelve a comprobar la respuesta y cambia la contraseña. */
    public void restablecer(String usuario, String respuesta, String nueva) {
        Usuario cuenta = comprobarIdentidad(usuario, respuesta);
        ReglasContrasena.exigir(nueva);
        if (cifrador.matches(nueva, cuenta.getHashContrasena())) {
            throw new Conflicto("La nueva contraseña debe ser distinta de la actual");
        }
        cuenta.setHashContrasena(cifrador.encode(nueva));
    }

    /**
     * Mismo resultado si el usuario no existe, si no tiene pregunta o si la respuesta es incorrecta:
     * un fallo más en el contador de ese login. Tras 5 fallos seguidos, el login queda bloqueado 15 minutos.
     */
    private Usuario comprobarIdentidad(String usuario, String respuesta) {
        String login = usuario.trim();
        long espera = limite.segundosBloqueo(login);
        if (espera > 0) {
            throw new Bloqueado(espera);
        }

        Usuario cuenta = repositorio.findByUsuario(login).orElse(null);
        String hash = cuenta != null && cuenta.tienePregunta() ? cuenta.getHashRespuesta() : null;
        // Se compara siempre (contra el señuelo si no hay hash) para que el tiempo de respuesta no delate nada.
        boolean coincide = cifrador.matches(PreguntasSeguridad.normalizar(respuesta), hash != null ? hash : hashSenuelo());

        if (!coincide || hash == null) {
            int restantes = limite.registrarFallo(login);
            if (restantes == 0) {
                throw new Bloqueado(limite.segundosBloqueo(login));
            }
            throw new VerificacionFallida(restantes);
        }
        limite.reiniciar(login);
        return cuenta;
    }

    private String hashSenuelo() {
        if (hashSenuelo == null) {
            hashSenuelo = cifrador.encode("respuesta-senuelo-electra");
        }
        return hashSenuelo;
    }

    /** Definir o cambiar la pregunta desde el perfil; pide la contraseña para que nadie más pueda hacerlo. */
    public void configurarPregunta(String usuario, String contrasena, String pregunta, String respuesta) {
        Usuario cuenta = buscar(usuario);
        if (!cifrador.matches(contrasena, cuenta.getHashContrasena())) {
            throw new NoAutorizado("La contraseña no es correcta");
        }
        cuenta.setPreguntaSeguridad(preguntaValida(pregunta));
        cuenta.setHashRespuesta(cifrarRespuesta(respuesta));
    }

    // ---------------------------------------------------------------- contraseña con sesión

    public void cambiarContrasena(String usuario, String actual, String nueva) {
        Usuario cuenta = buscar(usuario);
        if (!cifrador.matches(actual, cuenta.getHashContrasena())) {
            throw new NoAutorizado("La contraseña actual no es correcta");
        }
        ReglasContrasena.exigir(nueva);
        if (actual.equals(nueva)) {
            throw new Conflicto("La nueva contraseña debe ser distinta de la actual");
        }
        cuenta.setHashContrasena(cifrador.encode(nueva));
    }

    // ---------------------------------------------------------------- consultas y perfil

    @Transactional(readOnly = true)
    public Usuario buscar(String usuario) {
        String login = usuario.trim();
        return repositorio.findByUsuario(login)
                .orElseThrow(() -> new NoEncontrado("No existe el usuario " + login));
    }

    @Transactional(readOnly = true)
    public List<Usuario> listar() {
        return repositorio.findAllByOrderByNombreAsc();
    }

    public Usuario actualizarNombre(String usuario, String nombre) {
        Usuario cuenta = buscar(usuario);
        cuenta.setNombre(nombre.trim());
        return cuenta;
    }

    public Usuario actualizarAvatar(String usuario, AvatarDto avatar) {
        Usuario cuenta = buscar(usuario);
        cuenta.setAvatarColor(avatar.color());
        cuenta.setAvatarFondo(avatar.fondo());
        cuenta.setAvatarFoto(avatar.foto());
        return cuenta;
    }

    /**
     * Solo un administrador cambia roles, y nunca el suyo: así nadie se da más permisos a sí mismo
     * y siempre queda al menos un administrador. Quien no existe se trata igual que quien no es admin.
     */
    public Usuario actualizarRol(String usuario, String clave, String solicitante) {
        boolean esAdmin = repositorio.findByUsuario(solicitante.trim())
                .map(cuenta -> cuenta.getRol() == Rol.ADMINISTRADOR)
                .orElse(false);
        if (!esAdmin) {
            throw new Prohibido("Solo un administrador puede cambiar roles");
        }
        if (usuario.trim().equals(solicitante.trim())) {
            throw new Conflicto("Un administrador no puede cambiar su propio rol");
        }
        Rol rol = rolValido(clave);
        Usuario cuenta = buscar(usuario);
        cuenta.setRol(rol);
        return cuenta;
    }

    private Rol rolValido(String clave) {
        return Rol.desdeClave(clave.trim()).orElseThrow(
                () -> new SolicitudInvalida("Rol desconocido: " + clave + " (use tecnico, supervisor, auditor o admin)"));
    }

    private String preguntaValida(String pregunta) {
        if (!PreguntasSeguridad.esValida(pregunta)) {
            throw new SolicitudInvalida("Elige una de las preguntas de seguridad disponibles");
        }
        return pregunta.trim();
    }

    private String cifrarRespuesta(String respuesta) {
        String normalizada = PreguntasSeguridad.normalizar(respuesta);
        if (normalizada.length() < 3) {
            throw new SolicitudInvalida("La respuesta debe tener al menos 3 caracteres");
        }
        return cifrador.encode(normalizada);
    }
}
