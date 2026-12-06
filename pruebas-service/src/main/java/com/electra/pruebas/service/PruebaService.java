package com.electra.pruebas.service;

import com.electra.pruebas.client.ServicioUsuarios;
import com.electra.pruebas.client.UsuarioRemoto;
import com.electra.pruebas.dto.PruebaRequest;
import com.electra.pruebas.exception.NoEncontrado;
import com.electra.pruebas.exception.Prohibido;
import com.electra.pruebas.exception.SolicitudInvalida;
import com.electra.pruebas.model.Alcance;
import com.electra.pruebas.model.Prueba;
import com.electra.pruebas.repository.PruebaRepository;
import java.util.List;
import java.util.function.LongSupplier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reglas de negocio de las pruebas. Antes de guardar o consultar le pregunta a usuarios-service
 * (vía Feign) quién es el usuario, así cada uno ve solo lo que le corresponde según su rol.
 */
@Service
@Transactional
public class PruebaService {

    private final PruebaRepository repositorio;
    private final ServicioUsuarios usuarios;
    private final LongSupplier reloj;

    @Autowired
    public PruebaService(PruebaRepository repositorio, ServicioUsuarios usuarios) {
        this(repositorio, usuarios, System::currentTimeMillis);
    }

    /** Las pruebas entregan un reloj propio para fijar la hora de registro. */
    public PruebaService(PruebaRepository repositorio, ServicioUsuarios usuarios, LongSupplier reloj) {
        this.repositorio = repositorio;
        this.usuarios = usuarios;
        this.reloj = reloj;
    }

    public Prueba registrar(PruebaRequest datos) {
        UsuarioRemoto creador;
        try {
            creador = usuarios.obtener(datos.creadoPor());
        } catch (NoEncontrado e) {
            throw new SolicitudInvalida("El creador " + datos.creadoPor().trim() + " no existe en usuarios-service");
        }
        if (!creador.puedeRegistrarPruebas()) {
            // Supervisor: separación de funciones. Auditor: cuenta de solo lectura.
            throw new Prohibido("El rol " + creador.rol() + " no registra pruebas");
        }
        if ((datos.latitud() != null) != (datos.longitud() != null)) {
            throw new SolicitudInvalida("La ubicación debe incluir latitud y longitud, o ninguna");
        }

        Prueba prueba = new Prueba();
        prueba.setEquipo(datos.equipo().trim());
        prueba.setTipoPrueba(datos.tipoPrueba().trim());
        prueba.setFecha(datos.fecha());
        prueba.setHora(datos.hora());
        prueba.setMedicion(datos.medicion());
        prueba.setUnidad(datos.unidad().trim());
        prueba.setResultado(datos.resultado());
        prueba.setObservaciones(datos.observaciones() == null ? "" : datos.observaciones().trim());
        prueba.setFotoUrl(datos.fotoUrl());
        prueba.setLatitud(datos.latitud());
        prueba.setLongitud(datos.longitud());
        prueba.setCreadoPor(creador.usuario());
        prueba.setCreadoEn(reloj.getAsLong());
        return repositorio.save(prueba);
    }

    /** Pruebas visibles para el usuario, de la más reciente a la más antigua; equipo (opcional) filtra el historial. */
    @Transactional(readOnly = true)
    public List<Prueba> listar(String usuario, String equipo) {
        Alcance alcance = usuarios.alcanceDe(usuario);
        String filtroEquipo = equipo == null || equipo.isBlank() ? null : equipo.trim();
        return repositorio.buscar(alcance.creador(), alcance.creadosDesde(), filtroEquipo);
    }

    /** Una prueba que el usuario no puede ver responde igual que si no existiera (404). */
    @Transactional(readOnly = true)
    public Prueba buscar(long id, String usuario) {
        Alcance alcance = usuarios.alcanceDe(usuario);
        return repositorio.findById(id)
                .filter(alcance::puedeVer)
                .orElseThrow(() -> new NoEncontrado("No existe la prueba " + id));
    }

    @Transactional(readOnly = true)
    public List<String> equiposConRegistros(String usuario) {
        Alcance alcance = usuarios.alcanceDe(usuario);
        return repositorio.equipos(alcance.creador(), alcance.creadosDesde());
    }

    /** Solo quien la registró o un administrador pueden eliminar una prueba. */
    public void eliminar(long id, String usuario) {
        Prueba prueba = buscar(id, usuario);
        UsuarioRemoto solicitante = usuarios.obtener(usuario);
        if (!prueba.getCreadoPor().equals(solicitante.usuario()) && !"admin".equals(solicitante.rol())) {
            throw new Prohibido("Solo quien registró la prueba o un administrador puede eliminarla");
        }
        repositorio.delete(prueba);
    }

    /** Las pruebas de anterior pasan a nuevo (la cuenta cambió de login); devuelve cuántas cambiaron. */
    public int renombrarUsuario(String anterior, String nuevo) {
        return repositorio.renombrarCreador(anterior.trim(), nuevo.trim());
    }
}
