package com.electra.pruebas.repository;

import com.electra.pruebas.model.Prueba;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Acceso a la tabla pruebas. Cada filtro es opcional: si llega null, esa condición no se aplica
 * (así una sola consulta sirve para el técnico, el supervisor y el historial de un equipo).
 */
public interface PruebaRepository extends JpaRepository<Prueba, Long> {

    @Query("""
            SELECT p FROM Prueba p
            WHERE (:creador IS NULL OR p.creadoPor = :creador)
              AND (:desde IS NULL OR p.creadoEn >= :desde)
              AND (:equipo IS NULL OR p.equipo = :equipo)
            ORDER BY p.id DESC
            """)
    List<Prueba> buscar(@Param("creador") String creador, @Param("desde") Long desde, @Param("equipo") String equipo);

    @Query("""
            SELECT DISTINCT p.equipo FROM Prueba p
            WHERE (:creador IS NULL OR p.creadoPor = :creador)
              AND (:desde IS NULL OR p.creadoEn >= :desde)
            ORDER BY p.equipo ASC
            """)
    List<String> equipos(@Param("creador") String creador, @Param("desde") Long desde);

    /** Cambia el login guardado en creadoPor (cuando un administrador renombra una cuenta). */
    @Modifying
    @Query("UPDATE Prueba r SET r.creadoPor = :nuevo WHERE r.creadoPor = :anterior")
    int renombrarCreador(@Param("anterior") String anterior, @Param("nuevo") String nuevo);
}
