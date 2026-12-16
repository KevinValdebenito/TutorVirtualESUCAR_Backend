package cl.duoc.tutorvirtual.academico.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "hitos")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Hito {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 160)
    private String titulo;

    @Column(nullable = false, length = 600)
    private String descripcion;

    @Column(name = "formato_requerido", nullable = false, length = 200)
    private String formatoRequerido;

    @Column(name = "fecha_limite", nullable = false, length = 20)
    private String fechaLimite;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private EstadoHito estado = EstadoHito.POR_INICIAR;

    @Column(name = "porcentaje_avance", nullable = false)
    @Builder.Default
    private Integer porcentajeAvance = 0;

    @Column(nullable = false, length = 40)
    @Builder.Default
    private String ponderacion = "20%";

    @Column(nullable = false, length = 80)
    @Builder.Default
    private String asignatura = "Trabajo de Título II";

    @Column(name = "comentarios_docente", nullable = false, length = 600)
    @Builder.Default
    private String comentariosDocente = "";

    @Column(name = "criterios_evaluacion", nullable = false, length = 1000)
    @Builder.Default
    private String criteriosEvaluacion = "";
}
