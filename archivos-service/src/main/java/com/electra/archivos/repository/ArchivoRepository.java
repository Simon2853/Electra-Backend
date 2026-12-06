package com.electra.archivos.repository;

import com.electra.archivos.model.Archivo;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;

/** Acceso a la tabla archivos (los datos de cada imagen; la imagen está en disco). */
public interface ArchivoRepository extends JpaRepository<Archivo, String> {

    List<Archivo> findAllBySubidoPorOrderBySubidoEnDesc(String subidoPor);

    /** Cambia el login guardado en subidoPor (cuando un administrador renombra una cuenta). */
    @Modifying
    @Query("UPDATE Archivo r SET r.subidoPor = :nuevo WHERE r.subidoPor = :anterior")
    int renombrarAutor(@Param("anterior") String anterior, @Param("nuevo") String nuevo);
}
