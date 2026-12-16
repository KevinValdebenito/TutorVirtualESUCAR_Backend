package cl.duoc.tutorvirtual.academico.repository;

import cl.duoc.tutorvirtual.academico.model.EstadoHito;
import cl.duoc.tutorvirtual.academico.model.Hito;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HitoRepository extends JpaRepository<Hito, Long> {
    List<Hito> findAllByOrderByIdAsc();
    List<Hito> findByEstadoOrderByIdAsc(EstadoHito estado);
}
