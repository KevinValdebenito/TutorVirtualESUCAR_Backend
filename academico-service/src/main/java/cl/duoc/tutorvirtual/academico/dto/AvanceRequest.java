package cl.duoc.tutorvirtual.academico.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Solicitud para crear o actualizar un avance.
 * El correo del autor siempre se toma de la identidad autenticada en el token JWT.
 */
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

        String rutaAdjunto
) {}
