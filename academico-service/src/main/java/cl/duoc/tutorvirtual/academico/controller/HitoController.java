package cl.duoc.tutorvirtual.academico.controller;

import cl.duoc.tutorvirtual.academico.dto.HitoRequest;
import cl.duoc.tutorvirtual.academico.model.EstadoHito;
import cl.duoc.tutorvirtual.academico.model.Hito;
import cl.duoc.tutorvirtual.academico.service.AcademicoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/hitos")
@RequiredArgsConstructor
public class HitoController {

    private final AcademicoService academicoService;

    @GetMapping
    public ResponseEntity<List<Hito>> listar(@RequestParam(required = false) EstadoHito estado) {
        return ResponseEntity.ok(academicoService.listarHitos(estado));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Hito> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(academicoService.obtenerHito(id));
    }

    @PostMapping
    public ResponseEntity<Hito> crear(@Valid @RequestBody HitoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(academicoService.crearHito(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Hito> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody HitoRequest request) {
        return ResponseEntity.ok(academicoService.actualizarHito(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        academicoService.eliminarHito(id);
        return ResponseEntity.noContent().build();
    }
}
