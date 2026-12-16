package cl.duoc.tutorvirtual.academico.controller;

import cl.duoc.tutorvirtual.academico.dto.AvanceRequest;
import cl.duoc.tutorvirtual.academico.model.Avance;
import cl.duoc.tutorvirtual.academico.service.AcademicoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/avances")
@RequiredArgsConstructor
public class AvanceController {

    private final AcademicoService academicoService;

    @GetMapping
    public ResponseEntity<List<Avance>> listar(@RequestParam(required = false) Long hitoId) {
        return ResponseEntity.ok(academicoService.listarAvances(hitoId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Avance> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(academicoService.obtenerAvance(id));
    }

    @PostMapping
    public ResponseEntity<Avance> crear(@Valid @RequestBody AvanceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(academicoService.crearAvance(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Avance> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody AvanceRequest request) {
        return ResponseEntity.ok(academicoService.actualizarAvance(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        academicoService.eliminarAvance(id);
        return ResponseEntity.noContent().build();
    }
}
