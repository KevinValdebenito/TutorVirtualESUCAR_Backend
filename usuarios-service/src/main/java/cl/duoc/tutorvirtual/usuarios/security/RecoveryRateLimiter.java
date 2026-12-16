package cl.duoc.tutorvirtual.usuarios.security;

import cl.duoc.tutorvirtual.usuarios.exception.LimiteSolicitudesException;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limitador de frecuencia para solicitudes de recuperación de contraseña por (IP + identificador normalizado),
 * independiente de si la cuenta existe en base de datos para evitar enumeración y bloqueos desde IPs externas.
 */
@Component
public class RecoveryRateLimiter {

    private final ConcurrentHashMap<String, Instant> ultimasSolicitudes = new ConcurrentHashMap<>();

    public void verificarYRegistrar(String clientIp, String identificadorNormalizado, long cooldownSeconds) {
        if (cooldownSeconds <= 0) {
            return;
        }
        String ipSegura = (clientIp == null || clientIp.isBlank()) ? "unknown" : clientIp.trim();
        String idSeguro = (identificadorNormalizado == null) ? "" : identificadorNormalizado.trim().toLowerCase();
        String clave = ipSegura + "|" + idSeguro;
        Instant ahora = Instant.now();

        Instant previa = ultimasSolicitudes.get(clave);
        if (previa != null && ahora.isBefore(previa.plusSeconds(cooldownSeconds))) {
            throw new LimiteSolicitudesException(
                    "Demasiadas solicitudes desde este origen. Espera " + cooldownSeconds + " segundos e intenta nuevamente.");
        }
        ultimasSolicitudes.put(clave, ahora);
    }

    public void limpiar() {
        ultimasSolicitudes.clear();
    }
}
