package cl.duoc.tutorvirtual.usuarios.service;

import cl.duoc.tutorvirtual.usuarios.dto.*;
import cl.duoc.tutorvirtual.usuarios.exception.AutenticacionException;
import cl.duoc.tutorvirtual.usuarios.exception.RecursoNoEncontradoException;
import cl.duoc.tutorvirtual.usuarios.exception.ReglaNegocioException;
import cl.duoc.tutorvirtual.usuarios.model.RolUsuario;
import cl.duoc.tutorvirtual.usuarios.model.Usuario;
import cl.duoc.tutorvirtual.usuarios.repository.UsuarioRepository;
import cl.duoc.tutorvirtual.usuarios.security.JwtUtil;
import cl.duoc.tutorvirtual.usuarios.util.PasswordUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final JwtUtil jwtUtil;

    @Value("${app.recovery.demo-mode:true}")
    private boolean recoveryDemoMode;

    @Value("${app.recovery.expiration-minutes:15}")
    private long recoveryExpirationMinutes;

    @Transactional(readOnly = true)
    public AuthResponse iniciarSesion(LoginRequest request) {
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new AutenticacionException("Correo o contraseña incorrectos."));

        if (!usuario.isActivo()) {
            throw new AutenticacionException("La cuenta se encuentra desactivada. Contacte a un Administrador.");
        }

        if (!PasswordUtil.matches(request.password(), usuario.getPasswordHash())) {
            throw new AutenticacionException("Correo o contraseña incorrectos.");
        }

        UsuarioResponse response = UsuarioResponse.from(usuario);
        String token = jwtUtil.generarToken(usuario);
        return new AuthResponse(
                "Sesión iniciada correctamente como " + usuario.getRol().getNombreVisible(),
                token,
                response,
                response.permisos()
        );
    }

    /**
     * Registro público: siempre asigna rol ESTUDIANTE para evitar escalamiento de privilegios.
     */
    @Transactional
    public UsuarioResponse registrarPublico(RegisterRequest request) {
        return crearUsuarioConRol(request, RolUsuario.ESTUDIANTE);
    }

    /**
     * Creación administrativa: permite al rol ADMINISTRADOR asignar cualquiera de los 4 roles.
     */
    @Transactional
    public UsuarioResponse crearPorAdministrador(RegisterRequest request) {
        RolUsuario rol = request.rol() != null ? request.rol() : RolUsuario.ESTUDIANTE;
        return crearUsuarioConRol(request, rol);
    }

    private UsuarioResponse crearUsuarioConRol(RegisterRequest request, RolUsuario rol) {
        String emailLimpio = request.email().trim().toLowerCase();
        String rutLimpio = request.rut().trim();

        if (usuarioRepository.existsByEmailIgnoreCase(emailLimpio)) {
            throw new ReglaNegocioException("Ya existe un usuario registrado con el correo " + emailLimpio);
        }
        if (usuarioRepository.existsByRutIgnoreCase(rutLimpio)) {
            throw new ReglaNegocioException("Ya existe un usuario registrado con el RUT " + rutLimpio);
        }

        Usuario nuevo = Usuario.builder()
                .nombre(request.nombre().trim())
                .rut(rutLimpio)
                .grado(valorODefecto(request.grado(), rol == RolUsuario.ESTUDIANTE ? "Cabo 1°" : rol.getNombreVisible()))
                .email(emailLimpio)
                .passwordHash(PasswordUtil.hash(request.password()))
                .rol(rol)
                .asignatura(valorODefecto(request.asignatura(), "Trabajo de Título I"))
                .temaTesis(valorODefecto(request.temaTesis(), "Tema por definir según pauta ESUCAR"))
                .profesorGuia(valorODefecto(request.profesorGuia(), "Prof. Nelson Melo"))
                .direccion(valorODefecto(request.direccion(), "Escuela de Suboficiales de Carabineros, Macul"))
                .activo(true)
                .build();

        return UsuarioResponse.from(usuarioRepository.save(nuevo));
    }

    @Transactional
    public RecoverResponse solicitarRecuperacion(RecoverPasswordRequest request) {
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe una cuenta asociada al correo indicado."));

        if (!normalizarRut(usuario.getRut()).equalsIgnoreCase(normalizarRut(request.rut()))) {
            throw new ReglaNegocioException("El RUT ingresado no coincide con el titular del correo.");
        }

        String codigo = PasswordUtil.generarCodigoRecuperacion();
        LocalDateTime expiraEn = LocalDateTime.now().plusMinutes(recoveryExpirationMinutes);
        usuario.setCodigoRecuperacion(codigo);
        usuario.setCodigoRecuperacionExpiraEn(expiraEn);
        usuarioRepository.save(usuario);

        return new RecoverResponse(
                "Código de verificación generado (válido por " + recoveryExpirationMinutes + " minutos).",
                usuario.getEmail(),
                recoveryDemoMode ? codigo : null,
                expiraEn
        );
    }

    @Transactional
    public UsuarioResponse restablecerPassword(ResetPasswordRequest request) {
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe una cuenta asociada al correo indicado."));

        if (usuario.getCodigoRecuperacion() == null
                || !usuario.getCodigoRecuperacion().equals(request.codigoRecuperacion().trim())) {
            throw new ReglaNegocioException("El código de recuperación es inválido.");
        }

        if (usuario.getCodigoRecuperacionExpiraEn() == null
                || LocalDateTime.now().isAfter(usuario.getCodigoRecuperacionExpiraEn())) {
            usuario.setCodigoRecuperacion(null);
            usuario.setCodigoRecuperacionExpiraEn(null);
            usuarioRepository.save(usuario);
            throw new ReglaNegocioException("El código de recuperación ha expirado. Solicita uno nuevo.");
        }

        usuario.setPasswordHash(PasswordUtil.hash(request.nuevaPassword()));
        usuario.setCodigoRecuperacion(null);
        usuario.setCodigoRecuperacionExpiraEn(null);
        return UsuarioResponse.from(usuarioRepository.save(usuario));
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar(RolUsuario rol) {
        List<Usuario> usuarios = (rol == null)
                ? usuarioRepository.findAll()
                : usuarioRepository.findByRol(rol);
        return usuarios.stream().map(UsuarioResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioResponse obtenerPorId(Long id) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario con ID " + id + " no encontrado."));
        return UsuarioResponse.from(usuario);
    }

    @Transactional
    public UsuarioResponse actualizar(Long id, UpdateUsuarioRequest request, boolean esAdministrador) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario con ID " + id + " no encontrado."));

        if (request.email() != null && !request.email().isBlank()) {
            String nuevoEmail = request.email().trim().toLowerCase();
            if (!nuevoEmail.equalsIgnoreCase(usuario.getEmail())
                    && usuarioRepository.existsByEmailIgnoreCase(nuevoEmail)) {
                throw new ReglaNegocioException("El correo " + nuevoEmail + " ya está en uso por otro usuario.");
            }
            usuario.setEmail(nuevoEmail);
        }

        if (request.rut() != null && !request.rut().isBlank()) {
            String nuevoRut = request.rut().trim();
            if (!nuevoRut.equalsIgnoreCase(usuario.getRut())
                    && usuarioRepository.existsByRutIgnoreCase(nuevoRut)) {
                throw new ReglaNegocioException("El RUT " + nuevoRut + " ya está registrado.");
            }
            usuario.setRut(nuevoRut);
        }

        if (request.nombre() != null && !request.nombre().isBlank()) {
            usuario.setNombre(request.nombre().trim());
        }
        if (request.grado() != null && !request.grado().isBlank()) {
            usuario.setGrado(request.grado().trim());
        }
        if (request.asignatura() != null && !request.asignatura().isBlank()) {
            usuario.setAsignatura(request.asignatura().trim());
        }
        if (request.temaTesis() != null && !request.temaTesis().isBlank()) {
            usuario.setTemaTesis(request.temaTesis().trim());
        }
        if (request.profesorGuia() != null && !request.profesorGuia().isBlank()) {
            usuario.setProfesorGuia(request.profesorGuia().trim());
        }
        if (request.direccion() != null && !request.direccion().isBlank()) {
            usuario.setDireccion(request.direccion().trim());
        }
        if (esAdministrador) {
            if (request.rol() != null) {
                usuario.setRol(request.rol());
            }
            if (request.activo() != null) {
                usuario.setActivo(request.activo());
            }
        }
        if (request.nuevaPassword() != null && !request.nuevaPassword().isBlank()) {
            usuario.setPasswordHash(PasswordUtil.hash(request.nuevaPassword()));
        }

        return UsuarioResponse.from(usuarioRepository.save(usuario));
    }

    @Transactional
    public void eliminar(Long id) {
        if (!usuarioRepository.existsById(id)) {
            throw new RecursoNoEncontradoException("Usuario con ID " + id + " no encontrado.");
        }
        usuarioRepository.deleteById(id);
    }

    public List<RolInfoResponse> listarRoles() {
        return Arrays.stream(RolUsuario.values())
                .map(r -> new RolInfoResponse(r.name(), r.getNombreVisible(), r.getDescripcion(), r.getPermisos()))
                .toList();
    }

    private String valorODefecto(String valor, String defecto) {
        return (valor == null || valor.isBlank()) ? defecto : valor.trim();
    }

    private String normalizarRut(String rut) {
        return rut == null ? "" : rut.replace(".", "").replace(" ", "").trim();
    }
}
