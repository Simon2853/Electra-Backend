package com.electra.archivos.repository;

import com.electra.archivos.model.Archivo;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso a la tabla archivos (los datos de cada imagen; la imagen está en disco). */
public interface ArchivoRepository extends JpaRepository<Archivo, String> {

    List<Archivo> findAllBySubidoPorOrderBySubidoEnDesc(String subidoPor);
}
