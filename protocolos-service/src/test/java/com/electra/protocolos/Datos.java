package com.electra.protocolos;

import com.electra.protocolos.client.PruebaRemota;
import com.electra.protocolos.client.UsuarioRemoto;
import com.electra.protocolos.dto.ProtocoloRequest;
import com.electra.protocolos.model.EstadoProtocolo;
import com.electra.protocolos.model.NumeroProtocolo;
import com.electra.protocolos.model.Protocolo;

/** Datos de ejemplo compartidos por las pruebas unitarias. */
public final class Datos {

    public static final UsuarioRemoto TECNICO = new UsuarioRemoto("camila@duocuc.cl", "Camila", "tecnico", false, 100);
    public static final UsuarioRemoto SUPERVISOR = new UsuarioRemoto("jefe@duocuc.cl", "Jefe", "supervisor", true, 0);
    public static final UsuarioRemoto ADMIN = new UsuarioRemoto("admin@duocuc.cl", "Admin", "admin", true, 0);
    public static final UsuarioRemoto AUDITOR = new UsuarioRemoto("cliente@duocuc.cl", "Cliente", "auditor", true, 0);

    public static final PruebaRemota PRUEBA = new PruebaRemota(1, "TR-001", "Resistencia de aislamiento",
            "21/11/2026", "14:30", "125.5", "MΩ", "Aprobado");

    private Datos() {
    }

    public static ProtocoloRequest solicitud(String creadoPor) {
        return new ProtocoloRequest(" TR-001 ", "21/11/2026", " Camila Rojas ", " Revisión anual ", creadoPor);
    }

    public static ProtocoloRequest solicitud() {
        return solicitud(TECNICO.usuario());
    }

    public static Protocolo protocolo(long id, String creadoPor, String estado, long creadoEn) {
        Protocolo p = new Protocolo();
        p.setId(id);
        p.setNumero(NumeroProtocolo.desdeId(id));
        p.setEquipo("TR-001");
        p.setFecha("21/11/2026");
        p.setEstado(estado);
        p.setResponsable("Camila Rojas");
        p.setCreadoPor(creadoPor);
        p.setCreadoEn(creadoEn);
        return p;
    }

    public static Protocolo protocolo(long id, String creadoPor) {
        return protocolo(id, creadoPor, EstadoProtocolo.EN_TERRENO, 1_000);
    }

    public static Protocolo protocolo(long id, String creadoPor, String estado) {
        return protocolo(id, creadoPor, estado, 1_000);
    }

    public static Protocolo protocolo() {
        return protocolo(123, TECNICO.usuario());
    }
}
