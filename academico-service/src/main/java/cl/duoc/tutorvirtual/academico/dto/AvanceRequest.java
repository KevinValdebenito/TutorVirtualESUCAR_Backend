package cl.duoc.tutorvirtual.academico.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AvanceRequest(
        @NotNull(message = "El identificador del hito es obligatorio")
        Long hitoId,

        @NotBlank(message = "El título del avance es obligatorio")
        String titulo,

        @NotBlank(message = "La descripción del avance es obligatoria")
        String descripcion,

        String fecha,

        @Min(value = 1, message = "Las horas dedicadas deben ser al menos 1")
        Integer horasDedicadas,

        String rutaAdjunto,

        @NotBlank(message = "El correo del usuario autenticado es obligatorio")
        @Email(message = "El correo del autor debe tener formato válido")
        String autorEmail
) {}
