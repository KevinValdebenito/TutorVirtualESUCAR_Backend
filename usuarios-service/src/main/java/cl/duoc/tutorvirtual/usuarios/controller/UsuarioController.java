package cl.duoc.tutorvirtual.usuarios.controller;

import cl.duoc.tutorvirtual.usuarios.dto.*;
import cl.duoc.tutorvirtual.usuarios.model.RolUsuario;
import cl.duoc.tutorvirtual.usuarios.security.JwtAuthFilter;
import cl.duoc.tutorvirtual.usuarios.security.JwtUtil;
import cl.duoc.tutorvirtual.usuarios.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService usuarioService;

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of(
                "service", "usuarios-service",
                "status", "UP"
        ));
    }

    @GetMapping("/roles")
    public ResponseEntity<List<RolInfoResponse>> listarRoles() {
        return ResponseEntity.ok(usuarioService.listarRoles());
    }

    @GetMapping("/usuarios")
    public ResponseEntity<List<UsuarioResponse>> listar(@RequestParam(required = false) RolUsuario rol) {
        return ResponseEntity.ok(usuarioService.listar(rol));
    }

    @GetMapping("/usuarios/{id}")
    public ResponseEntity<UsuarioResponse> obtenerPorId(@PathVariable Long id) {
        return ResponseEntity.ok(usuarioService.obtenerPorId(id));
    }

    @PostMapping("/usuarios")
    public ResponseEntity<UsuarioResponse> crear(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.crearPorAdministrador(request));
    }

    @PutMapping("/usuarios/{id}")
    public ResponseEntity<UsuarioResponse> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUsuarioRequest request,
            HttpServletRequest httpRequest) {
        JwtUtil.JwtClaims claims = (JwtUtil.JwtClaims) httpRequest.getAttribute(JwtAuthFilter.ATTR_CLAIMS);
        boolean esAdmin = claims != null && claims.rol() == RolUsuario.ADMINISTRADOR;
        return ResponseEntity.ok(usuarioService.actualizar(id, request, esAdmin));
    }

    @DeleteMapping("/usuarios/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        usuarioService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
