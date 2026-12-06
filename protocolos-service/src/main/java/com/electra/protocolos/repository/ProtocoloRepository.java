package com.electra.protocolos.repository;

import com.electra.protocolos.model.Protocolo;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Acceso a la tabla protocolos. Cada filtro es opcional: si llega null, esa condición no se aplica. */
public interface ProtocoloRepository extends JpaRepository<Protocolo, Long> {

    Optional<Protocolo> findByNumero(String numero);

    @Query("""
            SELECT p FROM Protocolo p
            WHERE (:creador IS NULL OR p.creadoPor = :creador)
              AND (:desde IS NULL OR p.creadoEn >= :desde)
            ORDER BY p.id DESC
            """)
    List<Protocolo> buscar(@Param("creador") String creador, @Param("desde") Long desde);

    /** Mayor id existente (0 si no hay protocolos): sirve para anticipar el próximo número. */
    @Query("SELECT COALESCE(MAX(p.id), 0) FROM Protocolo p")
    long mayorId();

    /** Cambia el login guardado en creadoPor (cuando un administrador renombra una cuenta). */
    @Modifying
    @Query("UPDATE Protocolo r SET r.creadoPor = :nuevo WHERE r.creadoPor = :anterior")
    int renombrarCreador(@Param("anterior") String anterior, @Param("nuevo") String nuevo);

    /** Cambia el login guardado en formalizadoPor (cuando un administrador renombra una cuenta). */
    @Modifying
    @Query("UPDATE Protocolo r SET r.formalizadoPor = :nuevo WHERE r.formalizadoPor = :anterior")
    int renombrarFormalizador(@Param("anterior") String anterior, @Param("nuevo") String nuevo);
}
