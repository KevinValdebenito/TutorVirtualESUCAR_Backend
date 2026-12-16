package cl.duoc.tutorvirtual.usuarios.dto;

import java.time.LocalDateTime;

public record RecoverResponse(
        String mensaje,
        String codigoTemporal,
        LocalDateTime expiraEn,
        String avisoModoEvaluacion
) {}
