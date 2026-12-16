package cl.duoc.tutorvirtual.academico.repository;

import cl.duoc.tutorvirtual.academico.model.Avance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AvanceRepository extends JpaRepository<Avance, Long> {
    List<Avance> findAllByOrderByIdDesc();
    List<Avance> findByHitoIdOrderByIdDesc(Long hitoId);
    List<Avance> findByAutorEmailIgnoreCaseOrderByIdDesc(String autorEmail);
    List<Avance> findByHitoIdAndAutorEmailIgnoreCaseOrderByIdDesc(Long hitoId, String autorEmail);
    void deleteByHitoId(Long hitoId);
}
