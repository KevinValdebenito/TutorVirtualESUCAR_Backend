package cl.duoc.tutorvirtual.academico.dto;

import jakarta.validation.constraints.NotBlank;

public record FaqRequest(
        @NotBlank(message = "La categoría es obligatoria")
        String categoria,

        @NotBlank(message = "La pregunta es obligatoria")
        String pregunta,

        @NotBlank(message = "La respuesta es obligatoria")
        String respuesta
) {}
