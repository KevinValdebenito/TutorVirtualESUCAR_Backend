package cl.duoc.tutorvirtual.academico.security;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.time.Instant;
import java.util.Date;
import java.util.Set;

/**
 * Verificador de tokens JWT (HS256) basado en Nimbus JOSE+JWT,
 * validando firma, expiración, emisor (iss) y audiencia (aud).
 */
@Component
public class JwtUtil {

    private static final Set<String> ROLES_VALIDOS = Set.of(
            "ESTUDIANTE", "PROFESOR_GUIA", "COORDINADOR", "ADMINISTRADOR"
    );

    private final byte[] secretBytes;
    private final String expectedIssuer;
    private final String expectedAudience;

    public JwtUtil(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.issuer:tutorvirtual-esucar-usuarios}") String expectedIssuer,
            @Value("${app.jwt.audience:tutorvirtual-esucar-api}") String expectedAudience) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "JWT_SECRET es obligatorio y debe tener al menos 32 bytes para verificar HS256.");
        }
        this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        this.expectedIssuer = expectedIssuer;
        this.expectedAudience = expectedAudience;
    }

    public String generarTokenParaPruebas(
            Long userId, String email, String rol, long expirationSeconds) {
        return generarTokenPersonalizado(userId, email, rol, expectedIssuer, expectedAudience, expirationSeconds);
    }

    public String generarTokenPersonalizado(
            Long userId, String email, String rol, String issuer, String audience, long expirationSeconds) {
        Instant now = Instant.now();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(email)
                .issuer(issuer)
                .audience(audience)
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusSeconds(expirationSeconds)))
                .claim("uid", userId)
                .claim("rol", rol)
                .build();
        try {
            SignedJWT signedJWT = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
            signedJWT.sign(new MACSigner(secretBytes));
            return signedJWT.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException("No se pudo firmar token de prueba", e);
        }
    }

    public JwtClaims validarToken(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        try {
            SignedJWT signedJWT = SignedJWT.parse(token);
            if (!JWSAlgorithm.HS256.equals(signedJWT.getHeader().getAlgorithm())) {
                return null;
            }
            if (!signedJWT.verify(new MACVerifier(secretBytes))) {
                return null;
            }

            JWTClaimsSet claims = signedJWT.getJWTClaimsSet();
            Date exp = claims.getExpirationTime();
            if (exp == null || exp.toInstant().isBefore(Instant.now())) {
                return null;
            }
            if (!expectedIssuer.equals(claims.getIssuer())) {
                return null;
            }
            if (claims.getAudience() == null || !claims.getAudience().contains(expectedAudience)) {
                return null;
            }

            String sub = claims.getSubject();
            Long uid = claims.getLongClaim("uid");
            String rol = claims.getStringClaim("rol");
            if (sub == null || uid == null || rol == null || !ROLES_VALIDOS.contains(rol)) {
                return null;
            }
            return new JwtClaims(uid, sub, rol);
        } catch (ParseException | JOSEException | IllegalArgumentException e) {
            return null;
        }
    }

    public record JwtClaims(Long userId, String email, String rol) {}
}
