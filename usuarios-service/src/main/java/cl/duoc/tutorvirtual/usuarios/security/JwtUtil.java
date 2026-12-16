package cl.duoc.tutorvirtual.usuarios.security;

import cl.duoc.tutorvirtual.usuarios.model.RolUsuario;
import cl.duoc.tutorvirtual.usuarios.model.Usuario;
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

/**
 * Emisor y verificador de tokens JWT (HS256) basado en Nimbus JOSE+JWT,
 * validando firma, expiración, emisor (iss) y audiencia (aud).
 */
@Component
public class JwtUtil {

    private final byte[] secretBytes;
    private final String expectedIssuer;
    private final String expectedAudience;
    private final long expirationSeconds;

    public JwtUtil(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.issuer:tutorvirtual-esucar-usuarios}") String expectedIssuer,
            @Value("${app.jwt.audience:tutorvirtual-esucar-api}") String expectedAudience,
            @Value("${app.jwt.expiration-minutes:1440}") long expirationMinutes) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "JWT_SECRET es obligatorio y debe tener al menos 32 bytes para firmar HS256.");
        }
        this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        this.expectedIssuer = expectedIssuer;
        this.expectedAudience = expectedAudience;
        this.expirationSeconds = expirationMinutes * 60L;
    }

    public String generarToken(Usuario usuario) {
        Instant now = Instant.now();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(usuario.getEmail())
                .issuer(expectedIssuer)
                .audience(expectedAudience)
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusSeconds(expirationSeconds)))
                .claim("uid", usuario.getId())
                .claim("rol", usuario.getRol().name())
                .build();

        try {
            SignedJWT signedJWT = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
            signedJWT.sign(new MACSigner(secretBytes));
            return signedJWT.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException("No se pudo firmar el token JWT", e);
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
            String rolStr = claims.getStringClaim("rol");
            if (sub == null || uid == null || rolStr == null) {
                return null;
            }
            return new JwtClaims(uid, sub, RolUsuario.valueOf(rolStr));
        } catch (ParseException | JOSEException | IllegalArgumentException e) {
            return null;
        }
    }

    public record JwtClaims(Long userId, String email, RolUsuario rol) {}
}
