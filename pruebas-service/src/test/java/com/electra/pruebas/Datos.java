package com.electra.pruebas;

import com.electra.pruebas.client.UsuarioRemoto;
import com.electra.pruebas.dto.PruebaRequest;
import com.electra.pruebas.model.Prueba;

/** Datos de ejemplo compartidos por las pruebas unitarias. */
public final class Datos {

    public static final UsuarioRemoto TECNICO = new UsuarioRemoto("camila@duocuc.cl", "tecnico", false, 100);
    public static final UsuarioRemoto SUPERVISOR = new UsuarioRemoto("jefe@duocuc.cl", "supervisor", true, 500);
    public static final UsuarioRemoto ADMIN = new UsuarioRemoto("admin@duocuc.cl", "admin", true, 0);
    public static final UsuarioRemoto AUDITOR = new UsuarioRemoto("cliente@duocuc.cl", "auditor", true, 0);

    private Datos() {
    }

    public static PruebaRequest solicitud(String creadoPor, Double latitud, Double longitud) {
        return new PruebaRequest(" TR-001 ", "Resistencia de aislamiento", "21/11/2026", "14:30", "125.5", "MΩ",
                "Aprobado", " Sin novedad ", null, latitud, longitud, creadoPor);
    }

    public static PruebaRequest solicitud(String creadoPor) {
        return solicitud(creadoPor, -33.45, -70.66);
    }

    public static PruebaRequest solicitud() {
        return solicitud(TECNICO.usuario());
    }

    public static Prueba prueba(long id, String creadoPor, long creadoEn) {
        Prueba p = new Prueba();
        p.setId(id);
        p.setEquipo("TR-001");
        p.setTipoPrueba("Resistencia de aislamiento");
        p.setFecha("21/11/2026");
        p.setHora("14:30");
        p.setMedicion("125.5");
        p.setUnidad("MΩ");
        p.setResultado("Aprobado");
        p.setCreadoPor(creadoPor);
        p.setCreadoEn(creadoEn);
        return p;
    }

    public static Prueba prueba(long id, String creadoPor) {
        return prueba(id, creadoPor, 1_000);
    }

    public static Prueba prueba() {
        return prueba(1, TECNICO.usuario());
    }
}
