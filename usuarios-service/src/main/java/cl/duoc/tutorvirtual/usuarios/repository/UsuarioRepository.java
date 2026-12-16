package cl.duoc.tutorvirtual.usuarios.repository;

import cl.duoc.tutorvirtual.usuarios.model.RolUsuario;
import cl.duoc.tutorvirtual.usuarios.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByRutIgnoreCase(String rut);
    List<Usuario> findByRol(RolUsuario rol);
}
