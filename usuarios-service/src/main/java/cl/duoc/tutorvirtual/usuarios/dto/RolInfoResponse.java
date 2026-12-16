package cl.duoc.tutorvirtual.usuarios.dto;

import java.util.List;

public record RolInfoResponse(
        String codigo,
        String nombreVisible,
        String descripcion,
        List<String> permisos
) {}
