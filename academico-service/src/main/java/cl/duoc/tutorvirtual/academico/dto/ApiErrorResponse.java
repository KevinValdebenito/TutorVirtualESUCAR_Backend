package cl.duoc.tutorvirtual.academico.dto;

import java.time.Instant;
import java.util.Map;

public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String mensaje,
        Map<String, String> detalles
) {}
