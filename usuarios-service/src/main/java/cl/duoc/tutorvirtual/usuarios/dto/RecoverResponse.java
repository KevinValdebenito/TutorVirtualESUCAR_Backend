package cl.duoc.tutorvirtual.usuarios.dto;

import java.time.LocalDateTime;

public record RecoverResponse(
        String mensaje,
        String email,
        String codigoTemporal,
        LocalDateTime expiraEn
) {}
