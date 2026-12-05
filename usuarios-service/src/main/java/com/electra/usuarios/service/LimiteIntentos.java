package com.electra.usuarios.service;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Cuenta los intentos fallidos de recuperar la contraseña por cada login. Tras {@link #MAX_INTENTOS}
 * fallos seguidos, ese login queda bloqueado {@link #BLOQUEO_MS} (15 minutos).
 *
 * Se lleva en memoria y por login (exista o no la cuenta), para que un usuario inexistente se
 * comporte igual que uno real. Al reiniciar el servicio los contadores vuelven a cero.
 */
@Component
public class LimiteIntentos {

    public static final int MAX_INTENTOS = 5;
    public static final long BLOQUEO_MS = 15 * 60 * 1000L;

    private record Registro(int fallos, long bloqueadoHasta) {
    }

    private final Map<String, Registro> registros = new ConcurrentHashMap<>();
    private final LongSupplier reloj;

    @Autowired
    public LimiteIntentos() {
        this(System::currentTimeMillis);
    }

    /** Las pruebas entregan un reloj propio para simular el paso del tiempo. */
    public LimiteIntentos(LongSupplier reloj) {
        this.reloj = reloj;
    }

    /** Segundos que faltan para desbloquear (0 si no está bloqueado). Redondea hacia arriba. */
    public long segundosBloqueo(String usuario) {
        Registro registro = registros.get(clave(usuario));
        long restante = (registro == null ? 0 : registro.bloqueadoHasta()) - reloj.getAsLong();
        return restante > 0 ? (restante + 999) / 1000 : 0;
    }

    /** Suma un fallo y devuelve cuántos intentos quedan; al llegar a 0 la cuenta queda bloqueada. */
    public int registrarFallo(String usuario) {
        Registro actualizado = registros.compute(clave(usuario), (login, previo) -> {
            long ahora = reloj.getAsLong();
            // Un bloqueo que ya venció no cuenta: se parte de cero.
            boolean vigente = previo != null && (previo.bloqueadoHasta() == 0 || previo.bloqueadoHasta() > ahora);
            int fallos = (vigente ? previo.fallos() : 0) + 1;
            return fallos >= MAX_INTENTOS ? new Registro(fallos, ahora + BLOQUEO_MS) : new Registro(fallos, 0);
        });
        return Math.max(MAX_INTENTOS - actualizado.fallos(), 0);
    }

    public void reiniciar(String usuario) {
        registros.remove(clave(usuario));
    }

    // La BD compara logins sin distinguir mayúsculas: "Camila" y "camila" comparten contador.
    private static String clave(String usuario) {
        return usuario.trim().toLowerCase(Locale.ROOT);
    }
}
