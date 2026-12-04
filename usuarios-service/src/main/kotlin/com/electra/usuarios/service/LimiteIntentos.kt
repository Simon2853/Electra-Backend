package com.electra.usuarios.service

import org.springframework.stereotype.Component
import java.util.concurrent.ConcurrentHashMap

/**
 * Cuenta los intentos fallidos de recuperar la contraseña por cada login. Tras [MAX_INTENTOS]
 * fallos seguidos, ese login queda bloqueado [BLOQUEO_MS] (15 minutos).
 *
 * Se lleva en memoria y por login (exista o no la cuenta), para que un usuario inexistente se
 * comporte igual que uno real. Al reiniciar el servicio los contadores vuelven a cero.
 */
@Component
class LimiteIntentos(private val reloj: () -> Long = System::currentTimeMillis) {

    private data class Registro(val fallos: Int = 0, val bloqueadoHasta: Long = 0)

    private val registros = ConcurrentHashMap<String, Registro>()

    /** Segundos que faltan para desbloquear (0 si no está bloqueado). Redondea hacia arriba. */
    fun segundosBloqueo(usuario: String): Long {
        val restante = (registros[clave(usuario)]?.bloqueadoHasta ?: 0) - reloj()
        return if (restante > 0) (restante + 999) / 1000 else 0
    }

    /** Suma un fallo y devuelve cuántos intentos quedan; al llegar a 0 la cuenta queda bloqueada. */
    fun registrarFallo(usuario: String): Int {
        val actualizado = registros.compute(clave(usuario)) { _, previo ->
            // Un bloqueo que ya venció no cuenta: se parte de cero.
            val base = previo?.takeIf { it.bloqueadoHasta == 0L || it.bloqueadoHasta > reloj() } ?: Registro()
            val fallos = base.fallos + 1
            if (fallos >= MAX_INTENTOS) Registro(fallos, reloj() + BLOQUEO_MS) else Registro(fallos)
        }!!
        return (MAX_INTENTOS - actualizado.fallos).coerceAtLeast(0)
    }

    fun reiniciar(usuario: String) {
        registros.remove(clave(usuario))
    }

    // La BD compara logins sin distinguir mayúsculas: "Camila" y "camila" comparten contador.
    private fun clave(usuario: String) = usuario.trim().lowercase()

    companion object {
        const val MAX_INTENTOS = 5
        const val BLOQUEO_MS = 15 * 60 * 1000L
    }
}
