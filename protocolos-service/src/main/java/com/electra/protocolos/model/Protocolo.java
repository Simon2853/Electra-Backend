package com.electra.protocolos.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Tabla "protocolos" de la BD electra_protocolos: el documento que agrupa las pruebas de un equipo
 * y que el supervisor formaliza ante el cliente.
 *
 * El número ("#000123") se calcula a partir del id que asigna MySQL al insertar: como el id es
 * AUTO_INCREMENT, dos técnicos guardando al mismo tiempo nunca obtienen el mismo número.
 */
@Entity
@Table(name = "protocolos")
public class Protocolo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Queda null solo un instante, entre el INSERT y la asignación del número en la misma transacción. */
    @Column(unique = true, length = 10)
    private String numero;

    @Column(nullable = false, length = 20)
    private String equipo;

    @Column(nullable = false, length = 10)
    private String fecha;

    @Column(nullable = false, length = 30)
    private String estado = EstadoProtocolo.EN_TERRENO;

    @Column(nullable = false, length = 100)
    private String responsable;

    @Column(nullable = false, length = 1000)
    private String observaciones = "";

    /** Login de usuarios-service (texto, no llave foránea: cada servicio tiene su propia BD). */
    @Column(name = "creado_por", nullable = false, length = 100)
    private String creadoPor;

    @Column(name = "creado_en", nullable = false)
    private long creadoEn;

    /** Quién formalizó y cuándo: queda registrado porque la formalización tiene valor ante el cliente. */
    @Column(name = "formalizado_por", length = 100)
    private String formalizadoPor;

    @Column(name = "formalizado_en")
    private Long formalizadoEn;

    public boolean estaFormalizado() {
        return EstadoProtocolo.FORMALIZADO.equals(estado);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }

    public String getEquipo() { return equipo; }
    public void setEquipo(String equipo) { this.equipo = equipo; }

    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public String getResponsable() { return responsable; }
    public void setResponsable(String responsable) { this.responsable = responsable; }

    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }

    public String getCreadoPor() { return creadoPor; }
    public void setCreadoPor(String creadoPor) { this.creadoPor = creadoPor; }

    public long getCreadoEn() { return creadoEn; }
    public void setCreadoEn(long creadoEn) { this.creadoEn = creadoEn; }

    public String getFormalizadoPor() { return formalizadoPor; }
    public void setFormalizadoPor(String formalizadoPor) { this.formalizadoPor = formalizadoPor; }

    public Long getFormalizadoEn() { return formalizadoEn; }
    public void setFormalizadoEn(Long formalizadoEn) { this.formalizadoEn = formalizadoEn; }
}
