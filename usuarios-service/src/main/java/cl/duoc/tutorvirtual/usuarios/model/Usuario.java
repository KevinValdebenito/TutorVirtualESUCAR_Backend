package cl.duoc.tutorvirtual.usuarios.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "usuarios")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(nullable = false, unique = true, length = 20)
    private String rut;

    @Column(nullable = false, length = 60)
    private String grado;

    @Column(nullable = false, unique = true, length = 120)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 200)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RolUsuario rol;

    @Column(nullable = false, length = 100)
    private String asignatura;

    @Column(name = "tema_tesis", nullable = false, length = 300)
    private String temaTesis;

    @Column(name = "profesor_guia", nullable = false, length = 120)
    private String profesorGuia;

    @Column(nullable = false, length = 200)
    private String direccion;

    @Column(nullable = false)
    @Builder.Default
    private boolean activo = true;

    @Column(name = "codigo_recuperacion_hash", length = 200)
    private String codigoRecuperacionHash;

    @Column(name = "codigo_recuperacion_expira_en")
    private LocalDateTime codigoRecuperacionExpiraEn;

    @Column(name = "intentos_recuperacion", nullable = false)
    @Builder.Default
    private int intentosRecuperacion = 0;

    @Column(name = "ultima_solicitud_recuperacion")
    private LocalDateTime ultimaSolicitudRecuperacion;
}
