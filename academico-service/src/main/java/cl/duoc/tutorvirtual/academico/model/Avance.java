package cl.duoc.tutorvirtual.academico.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "avances")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Avance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "hito_id", nullable = false)
    private Long hitoId;

    @Column(name = "autor_usuario_id", nullable = false)
    private Long autorUsuarioId;

    @Column(nullable = false, length = 160)
    private String titulo;

    @Column(nullable = false, length = 800)
    private String descripcion;

    @Column(nullable = false, length = 20)
    private String fecha;

    @Column(name = "horas_dedicadas", nullable = false)
    @Builder.Default
    private Integer horasDedicadas = 1;

    @Column(name = "ruta_adjunto", length = 400)
    private String rutaAdjunto;

    @Column(name = "autor_email", length = 120)
    private String autorEmail;
}
