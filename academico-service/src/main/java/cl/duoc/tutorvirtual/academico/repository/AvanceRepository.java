package cl.duoc.tutorvirtual.academico.repository;

import cl.duoc.tutorvirtual.academico.model.Avance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AvanceRepository extends JpaRepository<Avance, Long> {
    List<Avance> findAllByOrderByIdDesc();
    List<Avance> findByHitoIdOrderByIdDesc(Long hitoId);
    List<Avance> findByAutorUsuarioIdOrderByIdDesc(Long autorUsuarioId);
    List<Avance> findByHitoIdAndAutorUsuarioIdOrderByIdDesc(Long hitoId, Long autorUsuarioId);
    List<Avance> findByAutorUsuarioIdIsNull();
    void deleteByHitoId(Long hitoId);
}
