package cl.duoc.tutorvirtual.academico.repository;

import cl.duoc.tutorvirtual.academico.model.PreguntaFrecuente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface PreguntaFrecuenteRepository extends JpaRepository<PreguntaFrecuente, Long> {

    List<PreguntaFrecuente> findAllByOrderByIdAsc();

    @Query("SELECT DISTINCT p.categoria FROM PreguntaFrecuente p ORDER BY p.categoria ASC")
    List<String> findDistinctCategorias();
}
