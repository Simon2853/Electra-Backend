package com.electra.usuarios.repository;

import com.electra.usuarios.model.Rol;
import com.electra.usuarios.model.Usuario;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso a la tabla usuarios; Spring Data genera las consultas a partir del nombre de cada método. */
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByUsuario(String usuario);

    boolean existsByUsuario(String usuario);

    List<Usuario> findAllByOrderByNombreAsc();

    boolean existsByRol(Rol rol);
}
