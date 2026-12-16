package cl.duoc.tutorvirtual.usuarios.controller;

import cl.duoc.tutorvirtual.usuarios.dto.*;
import cl.duoc.tutorvirtual.usuarios.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UsuarioService usuarioService;

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(usuarioService.iniciarSesion(request));
    }

    @PostMapping("/register")
    public ResponseEntity<UsuarioResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.registrarPublico(request));
    }

    @PostMapping("/recover")
    public ResponseEntity<RecoverResponse> recover(
            @Valid @RequestBody RecoverPasswordRequest request,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(usuarioService.solicitarRecuperacion(request, httpRequest.getRemoteAddr()));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, Object>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        UsuarioResponse actualizado = usuarioService.restablecerPassword(request);
        return ResponseEntity.ok(Map.of(
                "mensaje", "Contraseña actualizada correctamente.",
                "usuario", actualizado
        ));
    }
}
