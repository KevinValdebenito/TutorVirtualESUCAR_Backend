package cl.duoc.tutorvirtual.academico.security;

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

/**
 * Filtro de autenticación JWT y control de permisos por rol (RBAC) para Hitos, Avances y FAQs.
 */
@Component
@Order(1)
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    public static final String ATTR_CLAIMS = "auth.claims";

    private static final Set<String> ROLES_ADMIN_HITOS = Set.of("COORDINADOR", "ADMINISTRADOR");
    private static final Set<String> ROLES_EVALUAR_HITOS = Set.of("PROFESOR_GUIA", "COORDINADOR", "ADMINISTRADOR");
    private static final Set<String> ROLES_FAQS = Set.of("PROFESOR_GUIA", "COORDINADOR", "ADMINISTRADOR");
    private static final Set<String> ROLES_AVANCES = Set.of("ESTUDIANTE", "ADMINISTRADOR");

    private final JwtUtil jwtUtil;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String path = request.getRequestURI();
        String method = request.getMethod();

        if ("OPTIONS".equalsIgnoreCase(method)
                || !path.startsWith("/api/")
                || "/api/health".equals(path)) {
            filterChain.doFilter(request, response);
            return;
        }

        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            escribirError(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "No autenticado", "Se requiere un token Bearer válido para acceder a academico-service.");
            return;
        }

        JwtUtil.JwtClaims claims = jwtUtil.validarToken(authHeader.substring(7).trim());
        if (claims == null) {
            escribirError(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "Token inválido", "El token JWT es inválido o ha expirado.");
            return;
        }

        request.setAttribute(ATTR_CLAIMS, claims);

        // Todos los roles autenticados pueden leer (GET). Las mutaciones requieren privilegio del rol.
        if (!"GET".equalsIgnoreCase(method)) {
            String rol = claims.rol();
            if (path.startsWith("/api/hitos")) {
                if (("POST".equalsIgnoreCase(method) || "DELETE".equalsIgnoreCase(method))
                        && !ROLES_ADMIN_HITOS.contains(rol)) {
                    escribirError(response, HttpServletResponse.SC_FORBIDDEN,
                            "Acceso denegado", "Solo Coordinador o Administrador pueden crear o eliminar hitos.");
                    return;
                }
                if ("PUT".equalsIgnoreCase(method) && !ROLES_EVALUAR_HITOS.contains(rol)) {
                    escribirError(response, HttpServletResponse.SC_FORBIDDEN,
                            "Acceso denegado", "Solo Profesor Guía, Coordinador o Administrador pueden actualizar hitos.");
                    return;
                }
            } else if (path.startsWith("/api/avances")) {
                if (!ROLES_AVANCES.contains(rol)) {
                    escribirError(response, HttpServletResponse.SC_FORBIDDEN,
                            "Acceso denegado", "Solo Estudiante o Administrador pueden registrar o modificar avances.");
                    return;
                }
            } else if (path.startsWith("/api/faqs")) {
                if (!ROLES_FAQS.contains(rol)) {
                    escribirError(response, HttpServletResponse.SC_FORBIDDEN,
                            "Acceso denegado", "Solo Profesor Guía, Coordinador o Administrador pueden gestionar FAQs.");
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
