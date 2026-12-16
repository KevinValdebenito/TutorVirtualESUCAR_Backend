package cl.duoc.tutorvirtual.usuarios.dto;

import cl.duoc.tutorvirtual.usuarios.model.RolUsuario;
import cl.duoc.tutorvirtual.usuarios.model.Usuario;

import java.util.List;

public record UsuarioResponse(
        Long id,
        String nombre,
        String rut,
        String grado,
        String email,
        RolUsuario rol,
        String rolNombreVisible,
        String asignatura,
        String temaTesis,
        String profesorGuia,
        String direccion,
        boolean activo,
        List<String> permisos
) {
    public static UsuarioResponse from(Usuario u) {
        return new UsuarioResponse(
                u.getId(),
                u.getNombre(),
                u.getRut(),
                u.getGrado(),
                u.getEmail(),
                u.getRol(),
                u.getRol().getNombreVisible(),
                u.getAsignatura(),
                u.getTemaTesis(),
                u.getProfesorGuia(),
                u.getDireccion(),
                u.isActivo(),
                u.getRol().getPermisos()
        );
    }
}
