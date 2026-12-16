package cl.duoc.tutorvirtual.usuarios.dto;

public record RecoverResponse(
        String mensaje,
        String email,
        String codigoTemporal
) {}
