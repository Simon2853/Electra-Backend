package com.electra.usuarios.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Tabla "usuarios" de la BD electra_usuarios. La contraseña nunca se guarda: solo su hash BCrypt. */
@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Login (p. ej. un correo); único en toda la empresa. */
    @Column(nullable = false, unique = true, length = 100)
    private String usuario;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(name = "hash_contrasena", nullable = false)
    private String hashContrasena;

    @Enumerated(EnumType.STRING)
    // VARCHAR y no ENUM de MySQL: así agregar un rol nuevo no obliga a modificar la columna.
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Rol rol = Rol.POR_DEFECTO;

    @Column(name = "avatar_color", length = 20)
    private String avatarColor;

    @Column(name = "avatar_fondo", length = 20)
    private String avatarFondo;

    /** URL de la foto de perfil (la entrega archivos-service). */
    @Column(name = "avatar_foto", length = 500)
    private String avatarFoto;

    /** Creación de la cuenta (epoch ms): la app lo usa para decidir qué registros ve cada rol. */
    @Column(name = "creada_en", nullable = false)
    private long creadaEn = System.currentTimeMillis();

    /** Pregunta para recuperar la contraseña. Null en cuentas creadas antes de esta función. */
    @Column(name = "pregunta_seguridad", length = 150)
    private String preguntaSeguridad;

    /** Hash BCrypt de la respuesta normalizada (sin mayúsculas ni tildes); nunca la respuesta en texto plano. */
    @Column(name = "hash_respuesta")
    private String hashRespuesta;

    protected Usuario() {
        // Lo exige JPA.
    }

    public Usuario(String usuario, String nombre, String hashContrasena, Rol rol) {
        this.usuario = usuario;
        this.nombre = nombre;
        this.hashContrasena = hashContrasena;
        this.rol = rol;
    }

    public boolean tienePregunta() {
        return preguntaSeguridad != null && hashRespuesta != null;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getHashContrasena() { return hashContrasena; }
    public void setHashContrasena(String hashContrasena) { this.hashContrasena = hashContrasena; }

    public Rol getRol() { return rol; }
    public void setRol(Rol rol) { this.rol = rol; }

    public String getAvatarColor() { return avatarColor; }
    public void setAvatarColor(String avatarColor) { this.avatarColor = avatarColor; }

    public String getAvatarFondo() { return avatarFondo; }
    public void setAvatarFondo(String avatarFondo) { this.avatarFondo = avatarFondo; }

    public String getAvatarFoto() { return avatarFoto; }
    public void setAvatarFoto(String avatarFoto) { this.avatarFoto = avatarFoto; }

    public long getCreadaEn() { return creadaEn; }
    public void setCreadaEn(long creadaEn) { this.creadaEn = creadaEn; }

    public String getPreguntaSeguridad() { return preguntaSeguridad; }
    public void setPreguntaSeguridad(String preguntaSeguridad) { this.preguntaSeguridad = preguntaSeguridad; }

    public String getHashRespuesta() { return hashRespuesta; }
    public void setHashRespuesta(String hashRespuesta) { this.hashRespuesta = hashRespuesta; }
}
