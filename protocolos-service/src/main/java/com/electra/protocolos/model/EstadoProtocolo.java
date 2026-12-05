package com.electra.protocolos.model;

import java.util.List;

/** Estados posibles; los textos son los mismos que muestra la app (EstadosProtocolo). */
public final class EstadoProtocolo {

    public static final String EN_TERRENO = "Registrado en terreno";
    public static final String FORMALIZADO = "Formalizado";
    public static final List<String> TODOS = List.of(EN_TERRENO, FORMALIZADO);

    private EstadoProtocolo() {
    }
}
