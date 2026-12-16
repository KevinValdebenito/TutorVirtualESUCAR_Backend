package cl.duoc.tutorvirtual.academico.controller;

import cl.duoc.tutorvirtual.academico.dto.AvanceRequest;
import cl.duoc.tutorvirtual.academico.model.Avance;
import cl.duoc.tutorvirtual.academico.security.JwtAuthFilter;
import cl.duoc.tutorvirtual.academico.security.JwtUtil;
import cl.duoc.tutorvirtual.academico.service.AcademicoService;
import jakarta.servlet.http.HttpServletRequest;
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
    public ResponseEntity<List<Avance>> listar(
            @RequestParam(required = false) Long hitoId,
            HttpServletRequest httpRequest) {
        JwtUtil.JwtClaims solicitante = (JwtUtil.JwtClaims) httpRequest.getAttribute(JwtAuthFilter.ATTR_CLAIMS);
        return ResponseEntity.ok(academicoService.listarAvances(hitoId, solicitante));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Avance> obtener(
            @PathVariable Long id,
            HttpServletRequest httpRequest) {
        JwtUtil.JwtClaims solicitante = (JwtUtil.JwtClaims) httpRequest.getAttribute(JwtAuthFilter.ATTR_CLAIMS);
        return ResponseEntity.ok(academicoService.obtenerAvance(id, solicitante));
    }

    @PostMapping
    public ResponseEntity<Avance> crear(
            @Valid @RequestBody AvanceRequest request,
            HttpServletRequest httpRequest) {
        JwtUtil.JwtClaims autor = (JwtUtil.JwtClaims) httpRequest.getAttribute(JwtAuthFilter.ATTR_CLAIMS);
        return ResponseEntity.status(HttpStatus.CREATED).body(academicoService.crearAvance(request, autor));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Avance> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody AvanceRequest request,
            HttpServletRequest httpRequest) {
        JwtUtil.JwtClaims autor = (JwtUtil.JwtClaims) httpRequest.getAttribute(JwtAuthFilter.ATTR_CLAIMS);
        return ResponseEntity.ok(academicoService.actualizarAvance(id, request, autor));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id, HttpServletRequest httpRequest) {
        JwtUtil.JwtClaims autor = (JwtUtil.JwtClaims) httpRequest.getAttribute(JwtAuthFilter.ATTR_CLAIMS);
        academicoService.eliminarAvance(id, autor);
        return ResponseEntity.noContent().build();
    }
}
