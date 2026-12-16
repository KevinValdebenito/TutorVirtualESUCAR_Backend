package cl.duoc.tutorvirtual.usuarios.service;

import cl.duoc.tutorvirtual.usuarios.dto.*;
import cl.duoc.tutorvirtual.usuarios.exception.AutenticacionException;
import cl.duoc.tutorvirtual.usuarios.exception.LimiteSolicitudesException;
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
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private static final String MENSAJE_RECUPERACION_NEUTRO =
            "Si los datos ingresados coinciden con una cuenta institucional activa, "
                    + "se generó un código de verificación temporal.";
    private static final String AVISO_DEMO =
            "Solo para evaluación académica (app.recovery.demo-mode=true): en producción el código se envía por correo y nunca en la respuesta HTTP.";

    private final UsuarioRepository usuarioRepository;
    private final JwtUtil jwtUtil;

    @Value("${app.recovery.demo-mode:true}")
    private boolean recoveryDemoMode;

    @Value("${app.recovery.expiration-minutes:15}")
    private long recoveryExpirationMinutes;

    @Value("${app.recovery.max-attempts:5}")
    private int recoveryMaxAttempts;

    @Value("${app.recovery.cooldown-seconds:60}")
    private long recoveryCooldownSeconds;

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

    /**
     * Solicita código de recuperación sin revelar si el correo existe (anti-enumeración),
     * aplicando límite de frecuencia (cooldown) y guardando únicamente el hash PBKDF2 del código.
     */
    @Transactional
    public RecoverResponse solicitarRecuperacion(RecoverPasswordRequest request) {
        Optional<Usuario> opt = usuarioRepository.findByEmailIgnoreCase(request.email().trim());
        if (opt.isEmpty()) {
            return new RecoverResponse(MENSAJE_RECUPERACION_NEUTRO, null, null, null);
        }

        Usuario usuario = opt.get();
        LocalDateTime ahora = LocalDateTime.now();

        if (usuario.getUltimaSolicitudRecuperacion() != null
                && recoveryCooldownSeconds > 0
                && ahora.isBefore(usuario.getUltimaSolicitudRecuperacion().plusSeconds(recoveryCooldownSeconds))) {
            throw new LimiteSolicitudesException(
                    "Debes esperar " + recoveryCooldownSeconds + " segundos antes de solicitar un nuevo código.");
        }

        if (!usuario.isActivo()
                || !normalizarRut(usuario.getRut()).equalsIgnoreCase(normalizarRut(request.rut()))) {
            usuario.setUltimaSolicitudRecuperacion(ahora);
            usuarioRepository.save(usuario);
            return new RecoverResponse(MENSAJE_RECUPERACION_NEUTRO, null, null, null);
        }

        String codigoPlano = PasswordUtil.generarCodigoRecuperacion();
        LocalDateTime expiraEn = ahora.plusMinutes(recoveryExpirationMinutes);

        usuario.setCodigoRecuperacionHash(PasswordUtil.hash(codigoPlano));
        usuario.setCodigoRecuperacionExpiraEn(expiraEn);
        usuario.setIntentosRecuperacion(0);
        usuario.setUltimaSolicitudRecuperacion(ahora);
        usuarioRepository.save(usuario);

        return new RecoverResponse(
                MENSAJE_RECUPERACION_NEUTRO,
                recoveryDemoMode ? codigoPlano : null,
                expiraEn,
                recoveryDemoMode ? AVISO_DEMO : null
        );
    }

    /**
     * Verifica el código hasheado, su vencimiento y el máximo de intentos fallidos antes de cambiar la contraseña.
     */
    @Transactional(noRollbackFor = ReglaNegocioException.class)
    public UsuarioResponse restablecerPassword(ResetPasswordRequest request) {
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new ReglaNegocioException("El código de recuperación es inválido o ha expirado."));

        if (usuario.getCodigoRecuperacionHash() == null || usuario.getCodigoRecuperacionExpiraEn() == null) {
            throw new ReglaNegocioException("El código de recuperación es inválido o ha expirado.");
        }

        if (LocalDateTime.now().isAfter(usuario.getCodigoRecuperacionExpiraEn())) {
            limpiarRecuperacion(usuario);
            throw new ReglaNegocioException("El código de recuperación ha expirado. Solicita uno nuevo.");
        }

        if (!PasswordUtil.matches(request.codigoRecuperacion().trim(), usuario.getCodigoRecuperacionHash())) {
            int intentos = usuario.getIntentosRecuperacion() + 1;
            if (intentos >= recoveryMaxAttempts) {
                limpiarRecuperacion(usuario);
                throw new ReglaNegocioException(
                        "Se superó el máximo de intentos fallidos (" + recoveryMaxAttempts + "). Solicita un nuevo código.");
            }
            usuario.setIntentosRecuperacion(intentos);
            usuarioRepository.save(usuario);
            throw new ReglaNegocioException("El código de recuperación es inválido o ha expirado.");
        }

        usuario.setPasswordHash(PasswordUtil.hash(request.nuevaPassword()));
        limpiarRecuperacion(usuario);
        return UsuarioResponse.from(usuario);
    }

    private void limpiarRecuperacion(Usuario usuario) {
        usuario.setCodigoRecuperacionHash(null);
        usuario.setCodigoRecuperacionExpiraEn(null);
        usuario.setIntentosRecuperacion(0);
        usuarioRepository.save(usuario);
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
