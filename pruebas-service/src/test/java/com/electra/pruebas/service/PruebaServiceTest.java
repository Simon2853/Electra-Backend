package com.electra.pruebas.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.electra.pruebas.Datos;
import com.electra.pruebas.client.ServicioUsuarios;
import com.electra.pruebas.dto.PruebaRequest;
import com.electra.pruebas.exception.NoEncontrado;
import com.electra.pruebas.exception.Prohibido;
import com.electra.pruebas.exception.SolicitudInvalida;
import com.electra.pruebas.model.Alcance;
import com.electra.pruebas.model.Prueba;
import com.electra.pruebas.repository.PruebaRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** Pruebas de las reglas de negocio de PruebaService; repositorio y usuarios-service son mocks. */
class PruebaServiceTest {

    private static final String TECNICO = Datos.TECNICO.usuario();
    private static final String SUPERVISOR = Datos.SUPERVISOR.usuario();
    private static final String ADMIN = Datos.ADMIN.usuario();

    private final PruebaRepository repositorio = mock(PruebaRepository.class);
    private final ServicioUsuarios usuarios = mock(ServicioUsuarios.class);
    private PruebaService servicio;

    @BeforeEach
    void preparar() {
        servicio = new PruebaService(repositorio, usuarios, () -> 2_000L);
        when(repositorio.save(any(Prueba.class))).thenAnswer(llamada -> llamada.getArgument(0));
        when(usuarios.obtener(TECNICO)).thenReturn(Datos.TECNICO);
        when(usuarios.obtener(SUPERVISOR)).thenReturn(Datos.SUPERVISOR);
        when(usuarios.obtener(ADMIN)).thenReturn(Datos.ADMIN);
        when(usuarios.alcanceDe(TECNICO)).thenReturn(new Alcance(TECNICO, false, 100));
        when(usuarios.alcanceDe(SUPERVISOR)).thenReturn(new Alcance(SUPERVISOR, true, 500));
        when(usuarios.alcanceDe(ADMIN)).thenReturn(new Alcance(ADMIN, true, 0));
    }

    // ---------- registrar ----------

    @Test
    @DisplayName("registrar guarda la prueba limpia con el creador y la hora del servidor")
    void registrarGuardaLimpia() {
        ArgumentCaptor<Prueba> guardada = ArgumentCaptor.forClass(Prueba.class);

        servicio.registrar(Datos.solicitud());

        verify(repositorio).save(guardada.capture());
        Prueba p = guardada.getValue();
        assertEquals("TR-001", p.getEquipo());
        assertEquals("Sin novedad", p.getObservaciones());
        assertEquals(TECNICO, p.getCreadoPor());
        assertEquals(2_000L, p.getCreadoEn());
        assertEquals(-33.45, p.getLatitud());
    }

    @Test
    @DisplayName("registrar sin observaciones las guarda vacías")
    void registrarSinObservaciones() {
        PruebaRequest datos = Datos.solicitud();
        PruebaRequest sinObservaciones = new PruebaRequest(datos.equipo(), datos.tipoPrueba(), datos.fecha(),
                datos.hora(), datos.medicion(), datos.unidad(), datos.resultado(), null, null, null, null, datos.creadoPor());

        assertEquals("", servicio.registrar(sinObservaciones).getObservaciones());
    }

    @Test
    @DisplayName("registrar rechaza un creador que no existe en usuarios-service")
    void registrarCreadorInexistente() {
        when(usuarios.obtener("nadie")).thenThrow(new NoEncontrado("No existe el usuario nadie"));

        assertThrows(SolicitudInvalida.class, () -> servicio.registrar(Datos.solicitud("nadie")));
        verify(repositorio, never()).save(any());
    }

    @Test
    @DisplayName("el supervisor no puede registrar pruebas")
    void supervisorNoRegistra() {
        assertThrows(Prohibido.class, () -> servicio.registrar(Datos.solicitud(SUPERVISOR)));
    }

    @Test
    @DisplayName("el auditor es de solo lectura: no registra pruebas")
    void auditorNoRegistra() {
        when(usuarios.obtener(Datos.AUDITOR.usuario())).thenReturn(Datos.AUDITOR);

        Prohibido error = assertThrows(Prohibido.class, () -> servicio.registrar(Datos.solicitud(Datos.AUDITOR.usuario())));
        assertTrue(error.getMessage().contains("auditor"));
    }

    @Test
    @DisplayName("registrar exige latitud y longitud juntas")
    void registrarExigeUbicacionCompleta() {
        assertThrows(SolicitudInvalida.class, () -> servicio.registrar(Datos.solicitud(TECNICO, -33.45, null)));
        assertThrows(SolicitudInvalida.class, () -> servicio.registrar(Datos.solicitud(TECNICO, null, -70.66)));
        assertDoesNotThrow(() -> servicio.registrar(Datos.solicitud(TECNICO, null, null))); // sin GPS sí se permite
    }

    // ---------- consultas ----------

    @Test
    @DisplayName("el técnico lista solo sus pruebas")
    void tecnicoListaLasSuyas() {
        when(repositorio.buscar(TECNICO, null, null)).thenReturn(List.of(Datos.prueba()));

        assertEquals(1, servicio.listar(TECNICO, null).size());
    }

    @Test
    @DisplayName("el supervisor lista las de todos desde la creación de su cuenta y filtra por equipo")
    void supervisorListaTodasYFiltra() {
        when(repositorio.buscar(null, 500L, "TR-001")).thenReturn(List.of(Datos.prueba(), Datos.prueba(2, "otro")));

        assertEquals(2, servicio.listar(SUPERVISOR, " TR-001 ").size());
    }

    @Test
    @DisplayName("un equipo vacío se trata como sin filtro")
    void equipoVacioSinFiltro() {
        when(repositorio.buscar(TECNICO, null, null)).thenReturn(List.of());

        servicio.listar(TECNICO, "  ");

        verify(repositorio).buscar(TECNICO, null, null);
    }

    @Test
    @DisplayName("buscar devuelve la prueba visible y oculta la ajena como 404")
    void buscarOcultaAjena() {
        when(repositorio.findById(1L)).thenReturn(Optional.of(Datos.prueba(1, TECNICO)));
        when(repositorio.findById(2L)).thenReturn(Optional.of(Datos.prueba(2, "otro")));
        when(repositorio.findById(3L)).thenReturn(Optional.empty());

        assertEquals(1L, servicio.buscar(1, TECNICO).getId());
        assertThrows(NoEncontrado.class, () -> servicio.buscar(2, TECNICO));
        assertThrows(NoEncontrado.class, () -> servicio.buscar(3, TECNICO));
    }

    @Test
    @DisplayName("equiposConRegistros aplica el alcance del usuario")
    void equiposSegunAlcance() {
        when(repositorio.equipos(null, 500L)).thenReturn(List.of("RL-004", "TR-001"));

        assertEquals(List.of("RL-004", "TR-001"), servicio.equiposConRegistros(SUPERVISOR));
    }

    // ---------- eliminar ----------

    @Test
    @DisplayName("quien registró la prueba puede eliminarla")
    void creadorElimina() {
        Prueba prueba = Datos.prueba();
        when(repositorio.findById(1L)).thenReturn(Optional.of(prueba));

        servicio.eliminar(1, TECNICO);

        verify(repositorio).delete(prueba);
    }

    @Test
    @DisplayName("el administrador puede eliminar una prueba ajena")
    void adminEliminaAjena() {
        Prueba prueba = Datos.prueba(1, "otro");
        when(repositorio.findById(1L)).thenReturn(Optional.of(prueba));

        servicio.eliminar(1, ADMIN);

        verify(repositorio).delete(prueba);
    }

    @Test
    @DisplayName("el supervisor ve pruebas ajenas pero no puede eliminarlas")
    void supervisorNoElimina() {
        when(repositorio.findById(1L)).thenReturn(Optional.of(Datos.prueba(1, "otro")));

        assertThrows(Prohibido.class, () -> servicio.eliminar(1, SUPERVISOR));
        verify(repositorio, never()).delete(any());
    }

    @Test
    @DisplayName("renombrar usuario mueve sus pruebas al login nuevo")
    void renombrarUsuario() {
        when(repositorio.renombrarCreador("tec@demo.cl", "nuevo@demo.cl")).thenReturn(4);

        assertEquals(4, servicio.renombrarUsuario(" tec@demo.cl ", " nuevo@demo.cl "));
    }
}
