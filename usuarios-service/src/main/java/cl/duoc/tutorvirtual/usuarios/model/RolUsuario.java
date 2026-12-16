package cl.duoc.tutorvirtual.usuarios.model;

import java.util.List;

/**
 * Roles institucionales de Tutor Virtual ESUCAR con privilegios diferenciados.
 */
public enum RolUsuario {
    ESTUDIANTE(
            "Estudiante",
            "Funcionario alumno que consulta la guía metodológica, FAQs, registra avances y actualiza su perfil.",
            List.of("VER_GUIA", "VER_FAQS", "VER_HITOS", "REGISTRAR_AVANCES", "EDITAR_PERFIL")
    ),
    PROFESOR_GUIA(
            "Profesor Guía",
            "Docente guía que supervisa avances, ingresa comentarios docentes, aprueba hitos y gestiona FAQs.",
            List.of("VER_GUIA", "VER_FAQS", "GESTIONAR_FAQS", "VER_HITOS", "EVALUAR_HITOS", "VER_ESTUDIANTES", "EDITAR_PERFIL")
    ),
    COORDINADOR(
            "Coordinador Académico",
            "Jefatura de Estudio que administra el calendario ESUCAR 2026, crea/edita hitos y supervisa el progreso general.",
            List.of("VER_GUIA", "VER_FAQS", "GESTIONAR_FAQS", "VER_HITOS", "ADMINISTRAR_HITOS", "EVALUAR_HITOS", "VER_ESTUDIANTES", "EDITAR_PERFIL")
    ),
    ADMINISTRADOR(
            "Administrador",
            "Administrador del sistema con acceso completo CRUD sobre usuarios, roles, hitos, avances y FAQs.",
            List.of("VER_GUIA", "VER_FAQS", "GESTIONAR_FAQS", "VER_HITOS", "ADMINISTRAR_HITOS", "EVALUAR_HITOS", "REGISTRAR_AVANCES", "GESTIONAR_USUARIOS", "EDITAR_PERFIL")
    );

    private final String nombreVisible;
    private final String descripcion;
    private final List<String> permisos;

    RolUsuario(String nombreVisible, String descripcion, List<String> permisos) {
        this.nombreVisible = nombreVisible;
        this.descripcion = descripcion;
        this.permisos = permisos;
    }

    public String getNombreVisible() {
        return nombreVisible;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public List<String> getPermisos() {
        return permisos;
    }
}
