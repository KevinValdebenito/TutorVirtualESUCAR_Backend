package cl.duoc.tutorvirtual.academico.config;

import cl.duoc.tutorvirtual.academico.model.Avance;
import cl.duoc.tutorvirtual.academico.repository.AvanceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Migración segura para bases H2 creadas en versiones previas donde `autor_usuario_id` no existía.
 * Completa `autor_usuario_id` a partir del correo previo para las cuentas institucionales conocidas.
 */
@Component
@Order(1)
@RequiredArgsConstructor
public class AvanceLegacyMigrator implements CommandLineRunner {

    private static final Map<String, Long> IDS_INICIALES_POR_CORREO = Map.of(
            "rodrigo.morales@esucar.cl", 1L,
            "nelson.melo@esucar.cl", 2L,
            "claudia.fuentes@esucar.cl", 3L,
            "admin@esucar.cl", 4L
    );

    private final AvanceRepository avanceRepository;

    @Override
    public void run(String... args) {
        migrarAvancesSinPropietario();
    }

    public int migrarAvancesSinPropietario() {
        List<Avance> legados = avanceRepository.findByAutorUsuarioIdIsNull();
        if (legados.isEmpty()) {
            return 0;
        }
        int migrados = 0;
        for (Avance avance : legados) {
            String correo = avance.getAutorEmail() == null ? "" : avance.getAutorEmail().trim().toLowerCase();
            Long idAsignado = IDS_INICIALES_POR_CORREO.get(correo);
            if (idAsignado != null) {
                avance.setAutorUsuarioId(idAsignado);
                avanceRepository.save(avance);
                migrados++;
            }
        }
        return migrados;
    }
}
