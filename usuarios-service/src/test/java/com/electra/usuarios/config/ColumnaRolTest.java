package com.electra.usuarios.config;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

/** Pruebas de la conversión de usuarios.rol de ENUM a VARCHAR al arrancar. */
class ColumnaRolTest {

    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final ColumnaRol columna = new ColumnaRol(jdbc);

    @Test
    @DisplayName("una columna ENUM antigua se convierte a VARCHAR")
    void convierteEnum() {
        when(jdbc.queryForList(ColumnaRol.CONSULTA_TIPO, String.class)).thenReturn(List.of("enum"));

        columna.run(null);

        verify(jdbc).execute(ColumnaRol.CAMBIO_A_VARCHAR);
    }

    @Test
    @DisplayName("si ya es VARCHAR no se modifica nada")
    void varcharSeDejaIgual() {
        when(jdbc.queryForList(ColumnaRol.CONSULTA_TIPO, String.class)).thenReturn(List.of("varchar"));

        assertFalse(columna.convertirSiEsEnum());
        verify(jdbc, never()).execute(anyString());
    }

    @Test
    @DisplayName("si la tabla todavía no existe no se modifica nada")
    void sinTablaNoHaceNada() {
        when(jdbc.queryForList(ColumnaRol.CONSULTA_TIPO, String.class)).thenReturn(List.of());

        assertFalse(columna.convertirSiEsEnum());
        verify(jdbc, never()).execute(anyString());
    }

    @Test
    @DisplayName("reconoce ENUM sin importar mayúsculas")
    void enumEnMayusculas() {
        when(jdbc.queryForList(ColumnaRol.CONSULTA_TIPO, String.class)).thenReturn(List.of("ENUM"));

        assertTrue(columna.convertirSiEsEnum());
    }
}
