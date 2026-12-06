package com.electra.protocolos.service;

import com.electra.protocolos.client.PruebaRemota;
import com.electra.protocolos.client.ServiciosRemotos;
import com.electra.protocolos.client.UsuarioRemoto;
import com.electra.protocolos.dto.ProtocoloRequest;
import com.electra.protocolos.exception.Conflicto;
import com.electra.protocolos.exception.NoEncontrado;
import com.electra.protocolos.exception.Prohibido;
import com.electra.protocolos.exception.SolicitudInvalida;
import com.electra.protocolos.model.Alcance;
import com.electra.protocolos.model.EstadoProtocolo;
import com.electra.protocolos.model.NumeroProtocolo;
import com.electra.protocolos.model.Protocolo;
import com.electra.protocolos.repository.ProtocoloRepository;
import java.util.List;
import java.util.function.LongSupplier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reglas de negocio de los protocolos:
 * - el número correlativo lo asigna el servidor (único en toda la empresa);
 * - crean protocolos el técnico y el administrador; formalizan el supervisor y el administrador;
 * - un protocolo formalizado ya no se modifica ni se elimina (tiene valor ante el cliente).
 * Quién es cada usuario se le pregunta a usuarios-service vía Feign.
 */
@Service
@Transactional
public class ProtocoloService {

    private final ProtocoloRepository repositorio;
    private final ServiciosRemotos remotos;
    private final LongSupplier reloj;

    @Autowired
    public ProtocoloService(ProtocoloRepository repositorio, ServiciosRemotos remotos) {
        this(repositorio, remotos, System::currentTimeMillis);
    }

    /** Las pruebas entregan un reloj propio para fijar las fechas de creación y formalización. */
    public ProtocoloService(ProtocoloRepository repositorio, ServiciosRemotos remotos, LongSupplier reloj) {
        this.repositorio = repositorio;
        this.remotos = remotos;
        this.reloj = reloj;
    }

    public Protocolo crear(ProtocoloRequest datos) {
        UsuarioRemoto creador;
        try {
            creador = remotos.usuario(datos.creadoPor());
        } catch (NoEncontrado e) {
            throw new SolicitudInvalida("El creador " + datos.creadoPor().trim() + " no existe en usuarios-service");
        }
        if (!creador.puedeCrearProtocolos()) {
            // Supervisor: separación de funciones. Auditor: cuenta de solo lectura.
            throw new Prohibido("El rol " + creador.rol() + " no crea protocolos");
        }

        Protocolo nuevo = new Protocolo();
        nuevo.setEquipo(datos.equipo().trim());
        nuevo.setFecha(datos.fecha());
        nuevo.setResponsable(datos.responsable().trim());
        nuevo.setObservaciones(datos.observaciones() == null ? "" : datos.observaciones().trim());
        nuevo.setCreadoPor(creador.usuario());
        nuevo.setCreadoEn(reloj.getAsLong());

        Protocolo guardado = repositorio.save(nuevo);
        // El id lo acaba de asignar MySQL (AUTO_INCREMENT), así que el número no se puede repetir.
        guardado.setNumero(NumeroProtocolo.desdeId(guardado.getId()));
        return guardado;
    }

    /** Número que tendría el próximo protocolo; es referencial porque otro técnico podría guardar antes. */
    @Transactional(readOnly = true)
    public String siguienteNumero() {
        return NumeroProtocolo.desdeId(repositorio.mayorId() + 1);
    }

    @Transactional(readOnly = true)
    public List<Protocolo> listar(String usuario) {
        Alcance alcance = remotos.alcanceDe(usuario);
        return repositorio.buscar(alcance.creador(), alcance.creadosDesde());
    }

    /** Un protocolo que el usuario no puede ver responde igual que si no existiera (404). */
    @Transactional(readOnly = true)
    public Protocolo buscar(String numero, String usuario) {
        String normalizado = NumeroProtocolo.normalizar(numero)
                .orElseThrow(() -> new SolicitudInvalida("Número de protocolo inválido: " + numero));
        Alcance alcance = remotos.alcanceDe(usuario);
        return repositorio.findByNumero(normalizado)
                .filter(alcance::puedeVer)
                .orElseThrow(() -> new NoEncontrado("No existe el protocolo " + normalizado));
    }

    public Protocolo cambiarEstado(String numero, String estado, String usuario) {
        if (!EstadoProtocolo.TODOS.contains(estado)) {
            throw new SolicitudInvalida("Estado desconocido: " + estado);
        }
        Protocolo protocolo = buscar(numero, usuario);
        if (protocolo.getEstado().equals(estado)) {
            return protocolo;
        }
        if (protocolo.estaFormalizado()) {
            throw new Conflicto("El protocolo " + protocolo.getNumero() + " ya está formalizado y no cambia de estado");
        }

        // Solo queda un cambio posible: de "Registrado en terreno" a "Formalizado".
        UsuarioRemoto solicitante = remotos.usuario(usuario);
        if (!solicitante.puedeFormalizar()) {
            throw new Prohibido("El rol " + solicitante.rol() + " no puede formalizar protocolos");
        }
        protocolo.setEstado(EstadoProtocolo.FORMALIZADO);
        protocolo.setFormalizadoPor(solicitante.usuario());
        protocolo.setFormalizadoEn(reloj.getAsLong());
        return protocolo;
    }

    public Protocolo actualizarObservaciones(String numero, String observaciones, String usuario) {
        Protocolo protocolo = buscar(numero, usuario);
        if (protocolo.estaFormalizado()) {
            throw new Conflicto("El protocolo " + protocolo.getNumero() + " ya está formalizado y no se puede modificar");
        }
        UsuarioRemoto solicitante = remotos.usuario(usuario);
        if (!solicitante.puedeEditarObservaciones()) {
            throw new Prohibido("El rol " + solicitante.rol() + " es de solo lectura y no modifica observaciones");
        }
        protocolo.setObservaciones(observaciones.trim());
        return protocolo;
    }

    /** Pruebas del equipo del protocolo, pedidas a pruebas-service con el alcance de quien consulta. */
    @Transactional(readOnly = true)
    public List<PruebaRemota> pruebasDelProtocolo(String numero, String usuario) {
        Protocolo protocolo = buscar(numero, usuario);
        return remotos.pruebasDe(usuario, protocolo.getEquipo());
    }

    /** Solo quien lo creó o un administrador, y nunca si ya está formalizado. */
    public void eliminar(String numero, String usuario) {
        Protocolo protocolo = buscar(numero, usuario);
        if (protocolo.estaFormalizado()) {
            throw new Conflicto("El protocolo " + protocolo.getNumero() + " ya está formalizado y no se puede eliminar");
        }
        UsuarioRemoto solicitante = remotos.usuario(usuario);
        if (!protocolo.getCreadoPor().equals(solicitante.usuario()) && !"admin".equals(solicitante.rol())) {
            throw new Prohibido("Solo quien creó el protocolo o un administrador puede eliminarlo");
        }
        repositorio.delete(protocolo);
    }

    /** Los protocolos creados o formalizados por anterior pasan a nuevo; devuelve cuántos cambiaron. */
    public int renombrarUsuario(String anterior, String nuevo) {
        String antes = anterior.trim();
        String despues = nuevo.trim();
        return repositorio.renombrarCreador(antes, despues) + repositorio.renombrarFormalizador(antes, despues);
    }
}
