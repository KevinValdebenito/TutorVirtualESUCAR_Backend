package cl.duoc.tutorvirtual.academico.config;

import cl.duoc.tutorvirtual.academico.model.Avance;
import cl.duoc.tutorvirtual.academico.repository.AvanceRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Audita bases H2 previas donde la columna `autor_usuario_id` no existía.
 * Política segura: no adivina ni asigna IDs fijos (lo que podría asociar mal un propietario);
 * los registros legados quedan con `autor_usuario_id = null` (pendientes de asignación),
 * quedan ocultos para el rol ESTUDIANTE y permanecen visibles solo para supervisión/administración.
 */
@Component
@Order(1)
@RequiredArgsConstructor
public class AvanceLegacyMigrator implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AvanceLegacyMigrator.class);

    private final AvanceRepository avanceRepository;

    @Override
    public void run(String... args) {
        auditarAvancesPendientes();
    }

    public int auditarAvancesPendientes() {
        List<Avance> pendientes = avanceRepository.findByAutorUsuarioIdIsNull();
        if (!pendientes.isEmpty()) {
            log.warn(
                    "Se detectaron {} avance(s) legado(s) sin autor_usuario_id (pendientes de asignación). "
                            + "Quedan ocultos para estudiantes y disponibles solo para supervisión/administración.",
                    pendientes.size()
            );
        }
        return pendientes.size();
    }
}
