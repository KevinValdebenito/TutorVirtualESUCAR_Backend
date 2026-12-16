package cl.duoc.tutorvirtual.usuarios.dto;

import cl.duoc.tutorvirtual.usuarios.model.RolUsuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "El nombre completo es obligatorio")
        String nombre,

        @NotBlank(message = "El RUT es obligatorio")
        String rut,

        String grado,

        @NotBlank(message = "El correo institucional es obligatorio")
        @Email(message = "Debe ingresar un correo válido")
        String email,

        @NotBlank(message = "La contraseña es requerida")
        @Size(min = 6, message = "La contraseña debe tener al menos 6 caracteres")
        String password,

        RolUsuario rol,
        String asignatura,
        String temaTesis,
        String profesorGuia,
        String direccion
) {}
