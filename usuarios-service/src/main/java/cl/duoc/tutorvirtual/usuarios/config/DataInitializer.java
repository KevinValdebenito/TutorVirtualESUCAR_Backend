package cl.duoc.tutorvirtual.usuarios.config;

import cl.duoc.tutorvirtual.usuarios.model.RolUsuario;
import cl.duoc.tutorvirtual.usuarios.model.Usuario;
import cl.duoc.tutorvirtual.usuarios.repository.UsuarioRepository;
import cl.duoc.tutorvirtual.usuarios.util.PasswordUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Carga inicial de usuarios ficticios ESUCAR (1 por cada rol institucional) si la base está vacía.
 */
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;

    @Override
    public void run(String... args) {
        if (usuarioRepository.count() > 0) {
            return;
        }

        List<Usuario> iniciales = List.of(
                Usuario.builder()
                        .nombre("Sargento 2° Rodrigo Morales")
                        .rut("18.345.678-9")
                        .grado("Sargento 2°")
                        .email("rodrigo.morales@esucar.cl")
                        .passwordHash(PasswordUtil.hash("Esucar2026!"))
                        .rol(RolUsuario.ESTUDIANTE)
                        .asignatura("Trabajo de Título II")
                        .temaTesis("Optimización del patrullaje preventivo mediante análisis georreferenciado")
                        .profesorGuia("Prof. Nelson Melo")
                        .direccion("Av. Rodrigo de Araya 2601, Macul")
                        .activo(true)
                        .build(),
                Usuario.builder()
                        .nombre("Prof. Nelson Melo")
                        .rut("12.456.789-0")
                        .grado("Docente Guía")
                        .email("nelson.melo@esucar.cl")
                        .passwordHash(PasswordUtil.hash("Guia2026!"))
                        .rol(RolUsuario.PROFESOR_GUIA)
                        .asignatura("Trabajo de Título I y II")
                        .temaTesis("Dirección y evaluación metodológica de tesis ESUCAR")
                        .profesorGuia("Jefatura de Estudio ESUCAR")
                        .direccion("Escuela de Suboficiales de Carabineros, Macul")
                        .activo(true)
                        .build(),
                Usuario.builder()
                        .nombre("Suboficial Mayor Claudia Fuentes")
                        .rut("14.222.333-4")
                        .grado("Suboficial Mayor")
                        .email("claudia.fuentes@esucar.cl")
                        .passwordHash(PasswordUtil.hash("Coord2026!"))
                        .rol(RolUsuario.COORDINADOR)
                        .asignatura("Jefatura de Estudio ESUCAR")
                        .temaTesis("Coordinación Calendario Académico 2026")
                        .profesorGuia("Dirección Académica ESUCAR")
                        .direccion("Escuela de Suboficiales de Carabineros, Macul")
                        .activo(true)
                        .build(),
                Usuario.builder()
                        .nombre("Administrador TI ESUCAR")
                        .rut("11.111.111-1")
                        .grado("Administrador de Plataforma")
                        .email("admin@esucar.cl")
                        .passwordHash(PasswordUtil.hash("Admin2026!"))
                        .rol(RolUsuario.ADMINISTRADOR)
                        .asignatura("Administración del Sistema")
                        .temaTesis("Gestión integral de usuarios, roles y plataforma")
                        .profesorGuia("N/A")
                        .direccion("Escuela de Suboficiales de Carabineros, Macul")
                        .activo(true)
                        .build()
        );

        usuarioRepository.saveAll(iniciales);
    }
}
