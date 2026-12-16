package cl.duoc.tutorvirtual.academico.controller;

import cl.duoc.tutorvirtual.academico.dto.FaqRequest;
import cl.duoc.tutorvirtual.academico.model.PreguntaFrecuente;
import cl.duoc.tutorvirtual.academico.service.AcademicoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/faqs")
@RequiredArgsConstructor
public class FaqController {

    private final AcademicoService academicoService;

    @GetMapping
    public ResponseEntity<List<PreguntaFrecuente>> listar(
            @RequestParam(required = false) String categoria,
            @RequestParam(name = "q", required = false) String query) {
        return ResponseEntity.ok(academicoService.listarFaqs(categoria, query));
    }

    @GetMapping("/categorias")
    public ResponseEntity<List<String>> listarCategorias() {
        return ResponseEntity.ok(academicoService.listarCategoriasFaq());
    }

    @GetMapping("/{id}")
    public ResponseEntity<PreguntaFrecuente> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(academicoService.obtenerFaq(id));
    }

    @PostMapping
    public ResponseEntity<PreguntaFrecuente> crear(@Valid @RequestBody FaqRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(academicoService.crearFaq(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PreguntaFrecuente> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody FaqRequest request) {
        return ResponseEntity.ok(academicoService.actualizarFaq(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        academicoService.eliminarFaq(id);
        return ResponseEntity.noContent().build();
    }
}
