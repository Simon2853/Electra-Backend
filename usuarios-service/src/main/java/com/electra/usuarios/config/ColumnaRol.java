package com.electra.usuarios.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Bases creadas antes del rol auditor tienen la columna usuarios.rol como ENUM de MySQL con solo
 * los roles de ese momento, y rechazarían "AUDITOR". ddl-auto=update no cambia el tipo de una
 * columna existente, así que este paso la convierte a VARCHAR una sola vez al arrancar.
 * En una base nueva la columna ya nace VARCHAR (ver Usuario.rol) y aquí no se hace nada.
 */
@Component
@Order(0) // antes de AdminInicial
public class ColumnaRol implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ColumnaRol.class);

    static final String CONSULTA_TIPO = "SELECT DATA_TYPE FROM information_schema.COLUMNS "
            + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuarios' AND COLUMN_NAME = 'rol'";
    static final String CAMBIO_A_VARCHAR = "ALTER TABLE usuarios MODIFY rol VARCHAR(20) NOT NULL";

    private final JdbcTemplate jdbc;

    public ColumnaRol(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        convertirSiEsEnum();
    }

    /** true si tuvo que convertir la columna. */
    boolean convertirSiEsEnum() {
        List<String> tipo = jdbc.queryForList(CONSULTA_TIPO, String.class);
        if (tipo.isEmpty() || !"enum".equalsIgnoreCase(tipo.get(0))) {
            return false;
        }
        jdbc.execute(CAMBIO_A_VARCHAR);
        log.info("Columna usuarios.rol convertida de ENUM a VARCHAR(20) para admitir roles nuevos");
        return true;
    }
}
