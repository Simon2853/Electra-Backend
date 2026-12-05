package com.electra.pruebas.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/**
 * Tabla "pruebas" de la BD electra_pruebas: una medición eléctrica hecha en terreno.
 * Una prueba se registra una vez y no se edita (es evidencia); solo puede eliminarse.
 * creadoPor es el login de usuarios-service: se guarda como texto porque cada servicio
 * tiene su propia BD y no hay llaves foráneas entre servicios.
 */
@Entity
@Table(name = "pruebas", indexes = @Index(name = "idx_pruebas_equipo", columnList = "equipo"))
public class Prueba {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20)
    private String equipo;

    @Column(name = "tipo_prueba", nullable = false, length = 80)
    private String tipoPrueba;

    @Column(nullable = false, length = 10)
    private String fecha;

    @Column(nullable = false, length = 5)
    private String hora;

    @Column(nullable = false, length = 20)
    private String medicion;

    @Column(nullable = false, length = 10)
    private String unidad;

    @Column(nullable = false, length = 20)
    private String resultado;

    @Column(nullable = false, length = 1000)
    private String observaciones = "";

    /** URL de la foto de evidencia (la entrega archivos-service). */
    @Column(name = "foto_url", length = 500)
    private String fotoUrl;

    private Double latitud;

    private Double longitud;

    @Column(name = "creado_por", nullable = false, length = 100)
    private String creadoPor;

    /** Momento en que se guardó (epoch ms); lo pone el servidor, no la app. */
    @Column(name = "creado_en", nullable = false)
    private long creadoEn;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getEquipo() { return equipo; }
    public void setEquipo(String equipo) { this.equipo = equipo; }

    public String getTipoPrueba() { return tipoPrueba; }
    public void setTipoPrueba(String tipoPrueba) { this.tipoPrueba = tipoPrueba; }

    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }

    public String getHora() { return hora; }
    public void setHora(String hora) { this.hora = hora; }

    public String getMedicion() { return medicion; }
    public void setMedicion(String medicion) { this.medicion = medicion; }

    public String getUnidad() { return unidad; }
    public void setUnidad(String unidad) { this.unidad = unidad; }

    public String getResultado() { return resultado; }
    public void setResultado(String resultado) { this.resultado = resultado; }

    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }

    public String getFotoUrl() { return fotoUrl; }
    public void setFotoUrl(String fotoUrl) { this.fotoUrl = fotoUrl; }

    public Double getLatitud() { return latitud; }
    public void setLatitud(Double latitud) { this.latitud = latitud; }

    public Double getLongitud() { return longitud; }
    public void setLongitud(Double longitud) { this.longitud = longitud; }

    public String getCreadoPor() { return creadoPor; }
    public void setCreadoPor(String creadoPor) { this.creadoPor = creadoPor; }

    public long getCreadoEn() { return creadoEn; }
    public void setCreadoEn(long creadoEn) { this.creadoEn = creadoEn; }
}
