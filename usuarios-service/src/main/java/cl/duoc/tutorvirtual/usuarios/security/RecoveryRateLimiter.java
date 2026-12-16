package cl.duoc.tutorvirtual.usuarios.security;

import cl.duoc.tutorvirtual.usuarios.exception.LimiteSolicitudesException;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Limitador de frecuencia atómico por (IP + identificador normalizado) con limpieza de entradas vencidas.
 */
@Component
public class RecoveryRateLimiter {

    private final ConcurrentHashMap<String, Instant> expiraciones = new ConcurrentHashMap<>();

    public void verificarYRegistrar(String clientIp, String identificadorNormalizado, long cooldownSeconds) {
        if (cooldownSeconds <= 0) {
            return;
        }
        String ipSegura = (clientIp == null || clientIp.isBlank()) ? "unknown" : clientIp.trim();
        String idSeguro = (identificadorNormalizado == null) ? "" : identificadorNormalizado.trim().toLowerCase();
        String clave = ipSegura + "|" + idSeguro;
        Instant ahora = Instant.now();

        // Limpieza periódica de claves expiradas para evitar crecimiento indefinido en memoria
        expiraciones.entrySet().removeIf(entry -> !ahora.isBefore(entry.getValue()));

        AtomicBoolean bloqueado = new AtomicBoolean(false);
        expiraciones.compute(clave, (k, expiraEn) -> {
            if (expiraEn != null && ahora.isBefore(expiraEn)) {
                bloqueado.set(true);
                return expiraEn;
            }
            return ahora.plusSeconds(cooldownSeconds);
        });

        if (bloqueado.get()) {
            throw new LimiteSolicitudesException(
                    "Demasiadas solicitudes desde este origen. Espera " + cooldownSeconds + " segundos e intenta nuevamente.");
        }
    }

    public void limpiar() {
        expiraciones.clear();
    }
}
