package cl.duoc.tutorvirtual.usuarios.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record RecoverPasswordRequest(
        @NotBlank(message = "El correo institucional es obligatorio")
        @Email(message = "Debe ingresar un correo válido")
        String email,

        @NotBlank(message = "El RUT es obligatorio para validar identidad")
        String rut
) {}
