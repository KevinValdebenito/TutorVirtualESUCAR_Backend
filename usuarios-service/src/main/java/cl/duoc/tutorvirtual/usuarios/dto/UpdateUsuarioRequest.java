package cl.duoc.tutorvirtual.usuarios.dto;

import cl.duoc.tutorvirtual.usuarios.model.RolUsuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record UpdateUsuarioRequest(
        String nombre,
        String rut,
        String grado,

        @Email(message = "Debe ingresar un correo válido")
        String email,

        @Size(min = 6, message = "La contraseña debe tener al menos 6 caracteres")
        String nuevaPassword,

        RolUsuario rol,
        String asignatura,
        String temaTesis,
        String profesorGuia,
        String direccion,
        Boolean activo
) {}
