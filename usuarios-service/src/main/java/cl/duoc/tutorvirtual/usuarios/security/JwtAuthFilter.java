package cl.duoc.tutorvirtual.usuarios.security;

import cl.duoc.tutorvirtual.usuarios.model.RolUsuario;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Filtro de autenticación JWT y autorización por rol (RBAC) para endpoints de usuarios.
 */
@Component
@Order(1)
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    public static final String ATTR_CLAIMS = "auth.claims";
    private static final Pattern USUARIO_ID_PATH = Pattern.compile("^/api/usuarios/(\\d+)$");
    private static final Set<RolUsuario> ROLES_LECTURA_LISTADO = Set.of(
            RolUsuario.PROFESOR_GUIA, RolUsuario.COORDINADOR, RolUsuario.ADMINISTRADOR
    );

    private final JwtUtil jwtUtil;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String path = request.getRequestURI();
        String method = request.getMethod();

        if ("OPTIONS".equalsIgnoreCase(method) || !path.startsWith("/api/usuarios")) {
            filterChain.doFilter(request, response);
            return;
        }

        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            escribirError(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "No autenticado", "Se requiere un token Bearer válido para acceder a este recurso.");
            return;
        }

        JwtUtil.JwtClaims claims = jwtUtil.validarToken(authHeader.substring(7).trim());
        if (claims == null) {
            escribirError(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "Token inválido", "El token JWT es inválido o ha expirado.");
            return;
        }

        request.setAttribute(ATTR_CLAIMS, claims);

        // Control de acceso basado en roles (RBAC)
        if ("/api/usuarios".equals(path)) {
            if ("GET".equalsIgnoreCase(method) && !ROLES_LECTURA_LISTADO.contains(claims.rol())) {
                escribirError(response, HttpServletResponse.SC_FORBIDDEN,
                        "Acceso denegado", "Tu rol no tiene permisos para listar todos los usuarios.");
                return;
            }
            if ("POST".equalsIgnoreCase(method) && claims.rol() != RolUsuario.ADMINISTRADOR) {
                escribirError(response, HttpServletResponse.SC_FORBIDDEN,
                        "Acceso denegado", "Solo el rol Administrador puede crear usuarios con rol personalizado.");
                return;
            }
        } else {
            Matcher matcher = USUARIO_ID_PATH.matcher(path);
            if (matcher.matches()) {
                long targetId = Long.parseLong(matcher.group(1));
                boolean esDueno = claims.userId().equals(targetId);
                boolean esAdmin = claims.rol() == RolUsuario.ADMINISTRADOR;

                if ("GET".equalsIgnoreCase(method) && !esDueno && !ROLES_LECTURA_LISTADO.contains(claims.rol())) {
                    escribirError(response, HttpServletResponse.SC_FORBIDDEN,
                            "Acceso denegado", "Solo puedes consultar tu propio perfil.");
                    return;
                }
                if ("PUT".equalsIgnoreCase(method) && !esDueno && !esAdmin) {
                    escribirError(response, HttpServletResponse.SC_FORBIDDEN,
                            "Acceso denegado", "Solo puedes modificar tu propio perfil o contar con rol Administrador.");
                    return;
                }
                if ("DELETE".equalsIgnoreCase(method) && !esAdmin) {
                    escribirError(response, HttpServletResponse.SC_FORBIDDEN,
                            "Acceso denegado", "Solo el rol Administrador puede eliminar usuarios.");
                    return;
                }
            }
        }

        filterChain.doFilter(request, response);
    }

    private void escribirError(HttpServletResponse response, int status, String error, String mensaje)
            throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding("UTF-8");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        String body = "{\"timestamp\":\"" + Instant.now() + "\","
                + "\"status\":" + status + ","
                + "\"error\":\"" + error + "\","
                + "\"mensaje\":\"" + mensaje + "\","
                + "\"detalles\":{}}";
        response.getWriter().write(body);
    }
}
