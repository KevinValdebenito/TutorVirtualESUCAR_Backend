package cl.duoc.tutorvirtual.usuarios.dto;

import java.util.List;

public record AuthResponse(
        String mensaje,
        UsuarioResponse usuario,
        List<String> permisos
) {}
