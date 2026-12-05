package com.electra.archivos.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Tabla "archivos" de la BD electra_archivos. La imagen en sí está en disco (nombreEnDisco);
 * en MySQL quedan solo sus datos. El id es un UUID aleatorio: nadie puede adivinar la URL
 * de una foto ajena probando números seguidos.
 */
@Entity
@Table(name = "archivos")
public class Archivo {

    @Id
    @Column(length = 36)
    private String id;

    @Column(name = "nombre_original", nullable = false)
    private String nombreOriginal;

    @Column(name = "tipo_contenido", nullable = false, length = 20)
    private String tipoContenido;

    @Column(nullable = false)
    private long tamano;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Categoria categoria;

    /** Login de quien la subió (texto, no llave foránea: cada servicio tiene su propia BD). */
    @Column(name = "subido_por", nullable = false, length = 100)
    private String subidoPor;

    @Column(name = "subido_en", nullable = false)
    private long subidoEn;

    @Column(name = "nombre_en_disco", nullable = false, length = 50)
    private String nombreEnDisco;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getNombreOriginal() { return nombreOriginal; }
    public void setNombreOriginal(String nombreOriginal) { this.nombreOriginal = nombreOriginal; }

    public String getTipoContenido() { return tipoContenido; }
    public void setTipoContenido(String tipoContenido) { this.tipoContenido = tipoContenido; }

    public long getTamano() { return tamano; }
    public void setTamano(long tamano) { this.tamano = tamano; }

    public Categoria getCategoria() { return categoria; }
    public void setCategoria(Categoria categoria) { this.categoria = categoria; }

    public String getSubidoPor() { return subidoPor; }
    public void setSubidoPor(String subidoPor) { this.subidoPor = subidoPor; }

    public long getSubidoEn() { return subidoEn; }
    public void setSubidoEn(long subidoEn) { this.subidoEn = subidoEn; }

    public String getNombreEnDisco() { return nombreEnDisco; }
    public void setNombreEnDisco(String nombreEnDisco) { this.nombreEnDisco = nombreEnDisco; }
}
