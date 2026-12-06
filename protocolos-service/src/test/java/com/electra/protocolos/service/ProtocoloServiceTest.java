package com.electra.protocolos.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.electra.protocolos.Datos;
import com.electra.protocolos.client.ServiciosRemotos;
import com.electra.protocolos.client.UsuarioRemoto;
import com.electra.protocolos.dto.ProtocoloRequest;
import com.electra.protocolos.exception.Conflicto;
import com.electra.protocolos.exception.NoEncontrado;
import com.electra.protocolos.exception.Prohibido;
import com.electra.protocolos.exception.SolicitudInvalida;
import com.electra.protocolos.model.Alcance;
import com.electra.protocolos.model.EstadoProtocolo;
import com.electra.protocolos.model.Protocolo;
import com.electra.protocolos.repository.ProtocoloRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas de las reglas de negocio de ProtocoloService; repositorio y servicios remotos son mocks. */
class ProtocoloServiceTest {

    private static final String TECNICO = Datos.TECNICO.usuario();
    private static final String SUPERVISOR = Datos.SUPERVISOR.usuario();
    private static final String ADMIN = Datos.ADMIN.usuario();

    private final ProtocoloRepository repositorio = mock(ProtocoloRepository.class);
    private final ServiciosRemotos remotos = mock(ServiciosRemotos.class);
    private ProtocoloService servicio;

    @BeforeEach
    void preparar() {
        servicio = new ProtocoloService(repositorio, remotos, () -> 5_000L);
        for (UsuarioRemoto u : List.of(Datos.TECNICO, Datos.SUPERVISOR, Datos.ADMIN, Datos.AUDITOR)) {
            when(remotos.usuario(u.usuario())).thenReturn(u);
            when(remotos.alcanceDe(u.usuario())).thenReturn(new Alcance(u.usuario(), u.veRegistrosDeTodos(), u.creadaEn()));
        }
        // Simula el AUTO_INCREMENT de MySQL: al guardar, el protocolo recibe el id 124.
        when(repositorio.save(any(Protocolo.class))).thenAnswer(llamada -> {
            Protocolo protocolo = llamada.getArgument(0);
            protocolo.setId(124L);
            return protocolo;
        });
    }

    private void existe(Protocolo protocolo) {
        when(repositorio.findByNumero(protocolo.getNumero())).thenReturn(Optional.of(protocolo));
    }

    // ---------- crear ----------

    @Test
    @DisplayName("crear asigna el número a partir del id y deja el estado en terreno")
    void crearAsignaNumero() {
        Protocolo creado = servicio.crear(Datos.solicitud());

        assertEquals("#000124", creado.getNumero());
        assertEquals(EstadoProtocolo.EN_TERRENO, creado.getEstado());
        assertEquals("TR-001", creado.getEquipo());
        assertEquals("Camila Rojas", creado.getResponsable());
        assertEquals("Revisión anual", creado.getObservaciones());
        assertEquals(TECNICO, creado.getCreadoPor());
        assertEquals(5_000L, creado.getCreadoEn());
    }

    @Test
    @DisplayName("crear sin observaciones las deja vacías")
    void crearSinObservaciones() {
        ProtocoloRequest datos = new ProtocoloRequest("TR-001", "21/11/2026", "Camila Rojas", null, TECNICO);

        assertEquals("", servicio.crear(datos).getObservaciones());
    }

    @Test
    @DisplayName("crear rechaza un creador inexistente y al supervisor")
    void crearRechazaCreadorInvalido() {
        when(remotos.usuario("nadie")).thenThrow(new NoEncontrado("No existe el usuario nadie"));

        assertThrows(SolicitudInvalida.class, () -> servicio.crear(Datos.solicitud("nadie")));
        assertThrows(Prohibido.class, () -> servicio.crear(Datos.solicitud(SUPERVISOR)));
        verify(repositorio, never()).save(any());
    }

    @Test
    @DisplayName("siguienteNumero es el mayor id más uno")
    void siguienteNumero() {
        when(repositorio.mayorId()).thenReturn(123L);

        assertEquals("#000124", servicio.siguienteNumero());
    }

    // ---------- consultas ----------

    @Test
    @DisplayName("listar aplica el alcance del usuario")
    void listarSegunAlcance() {
        when(repositorio.buscar(TECNICO, null)).thenReturn(List.of(Datos.protocolo()));
        when(repositorio.buscar(null, 0L)).thenReturn(List.of(Datos.protocolo(), Datos.protocolo(2, "otro")));

        assertEquals(1, servicio.listar(TECNICO).size());
        assertEquals(2, servicio.listar(SUPERVISOR).size());
    }

    @Test
    @DisplayName("buscar normaliza el número, oculta los ajenos y rechaza números inválidos")
    void buscarNormalizaYOculta() {
        existe(Datos.protocolo());
        existe(Datos.protocolo(7, "otro"));

        assertEquals(123L, servicio.buscar("123", TECNICO).getId());
        assertThrows(NoEncontrado.class, () -> servicio.buscar("7", TECNICO));
        assertThrows(SolicitudInvalida.class, () -> servicio.buscar("abc", TECNICO));
    }

    @Test
    @DisplayName("pruebasDelProtocolo pide a pruebas-service las del equipo del protocolo")
    void pruebasDelProtocolo() {
        existe(Datos.protocolo());
        when(remotos.pruebasDe(TECNICO, "TR-001")).thenReturn(List.of(Datos.PRUEBA));

        assertEquals(List.of(Datos.PRUEBA), servicio.pruebasDelProtocolo("#000123", TECNICO));
    }

    // ---------- estados ----------

    @Test
    @DisplayName("el supervisor formaliza y queda registrado quién y cuándo")
    void supervisorFormaliza() {
        existe(Datos.protocolo());

        Protocolo formalizado = servicio.cambiarEstado("123", EstadoProtocolo.FORMALIZADO, SUPERVISOR);

        assertEquals(EstadoProtocolo.FORMALIZADO, formalizado.getEstado());
        assertEquals(SUPERVISOR, formalizado.getFormalizadoPor());
        assertEquals(5_000L, formalizado.getFormalizadoEn());
    }

    @Test
    @DisplayName("el técnico no puede formalizar")
    void tecnicoNoFormaliza() {
        existe(Datos.protocolo());

        assertThrows(Prohibido.class, () -> servicio.cambiarEstado("123", EstadoProtocolo.FORMALIZADO, TECNICO));
    }

    @Test
    @DisplayName("un formalizado no vuelve atrás y repetir el mismo estado no cambia nada")
    void formalizadoNoVuelveAtras() {
        Protocolo protocolo = Datos.protocolo(123, TECNICO, EstadoProtocolo.FORMALIZADO);
        existe(protocolo);

        assertSame(protocolo, servicio.cambiarEstado("123", EstadoProtocolo.FORMALIZADO, SUPERVISOR));
        assertThrows(Conflicto.class, () -> servicio.cambiarEstado("123", EstadoProtocolo.EN_TERRENO, SUPERVISOR));
    }

    @Test
    @DisplayName("cambiarEstado rechaza estados desconocidos")
    void estadoDesconocido() {
        assertThrows(SolicitudInvalida.class, () -> servicio.cambiarEstado("123", "Aprobado", SUPERVISOR));
    }

    // ---------- observaciones y eliminación ----------

    @Test
    @DisplayName("las observaciones se editan mientras no esté formalizado")
    void observacionesSoloSinFormalizar() {
        existe(Datos.protocolo());
        existe(Datos.protocolo(8, TECNICO, EstadoProtocolo.FORMALIZADO));

        assertEquals("Cambio de aceite",
                servicio.actualizarObservaciones("123", "  Cambio de aceite ", TECNICO).getObservaciones());
        assertThrows(Conflicto.class, () -> servicio.actualizarObservaciones("8", "otra", TECNICO));
    }

    @Test
    @DisplayName("el auditor es de solo lectura: no crea, no formaliza ni edita observaciones")
    void auditorSoloLectura() {
        String auditor = Datos.AUDITOR.usuario();
        Protocolo protocolo = Datos.protocolo();
        String antes = protocolo.getObservaciones();
        existe(protocolo);

        assertThrows(Prohibido.class, () -> servicio.crear(Datos.solicitud(auditor)));
        assertThrows(Prohibido.class, () -> servicio.cambiarEstado("123", EstadoProtocolo.FORMALIZADO, auditor));
        assertThrows(Prohibido.class, () -> servicio.actualizarObservaciones("123", "cambio", auditor));
        assertEquals(antes, protocolo.getObservaciones()); // no se modificó
        assertEquals(EstadoProtocolo.EN_TERRENO, protocolo.getEstado());
    }

    @Test
    @DisplayName("eliminar lo permite al creador y al admin, nunca si está formalizado")
    void eliminarSegunPermisos() {
        Protocolo propio = Datos.protocolo();
        Protocolo ajeno = Datos.protocolo(9, "otro");
        existe(propio);
        existe(ajeno);
        existe(Datos.protocolo(10, TECNICO, EstadoProtocolo.FORMALIZADO));

        servicio.eliminar("123", TECNICO);
        servicio.eliminar("9", ADMIN);
        assertThrows(Prohibido.class, () -> servicio.eliminar("9", SUPERVISOR));
        assertThrows(Conflicto.class, () -> servicio.eliminar("10", ADMIN));

        verify(repositorio).delete(propio);
        verify(repositorio).delete(ajeno);
        verify(repositorio, times(2)).delete(any());
    }

    @Test
    @DisplayName("renombrar usuario cambia quién creó y quién formalizó")
    void renombrarUsuario() {
        when(repositorio.renombrarCreador("jefe@duocuc.cl", "nuevo@demo.cl")).thenReturn(1);
        when(repositorio.renombrarFormalizador("jefe@duocuc.cl", "nuevo@demo.cl")).thenReturn(2);

        assertEquals(3, servicio.renombrarUsuario(" jefe@duocuc.cl ", "nuevo@demo.cl"));
    }
}
