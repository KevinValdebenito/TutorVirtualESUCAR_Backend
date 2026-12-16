package cl.duoc.tutorvirtual.academico.dto;

import cl.duoc.tutorvirtual.academico.model.EstadoHito;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record HitoRequest(
        @NotBlank(message = "El título del hito es obligatorio")
        String titulo,

        @NotBlank(message = "La descripción del hito es obligatoria")
        String descripcion,

        String formatoRequerido,

        @NotBlank(message = "La fecha límite es obligatoria (dd/MM/yyyy)")
        String fechaLimite,

        EstadoHito estado,

        @Min(value = 0, message = "El porcentaje mínimo es 0")
        @Max(value = 100, message = "El porcentaje máximo es 100")
        Integer porcentajeAvance,

        String ponderacion,
        String asignatura,
        String comentariosDocente,
        String criteriosEvaluacion
) {}
