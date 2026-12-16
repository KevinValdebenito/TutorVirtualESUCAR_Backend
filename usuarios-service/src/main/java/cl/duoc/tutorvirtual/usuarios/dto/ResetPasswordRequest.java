package cl.duoc.tutorvirtual.usuarios.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(
        @NotBlank(message = "El correo institucional es obligatorio")
        @Email(message = "Debe ingresar un correo válido")
        String email,

        @NotBlank(message = "El código de recuperación es obligatorio")
        String codigoRecuperacion,

        @NotBlank(message = "La nueva contraseña es requerida")
        @Size(min = 6, message = "La contraseña debe tener al menos 6 caracteres")
        String nuevaPassword
) {}
