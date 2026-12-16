package cl.duoc.tutorvirtual.usuarios.security;

import cl.duoc.tutorvirtual.usuarios.model.RolUsuario;
import cl.duoc.tutorvirtual.usuarios.model.Usuario;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Generador y verificador de tokens JWT firmados con HMAC-SHA256 (HS256).
 */
@Component
public class JwtUtil {

    private static final String HEADER_B64 = base64Url("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
    private static final Pattern STRING_CLAIM = Pattern.compile("\"([a-zA-Z]+)\"\\s*:\\s*\"([^\"]*)\"");
    private static final Pattern NUMBER_CLAIM = Pattern.compile("\"([a-zA-Z]+)\"\\s*:\\s*(\\d+)");

    private final byte[] secretBytes;
    private final long expirationSeconds;

    public JwtUtil(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-minutes:1440}") long expirationMinutes) {
        this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        this.expirationSeconds = expirationMinutes * 60L;
    }

    public String generarToken(Usuario usuario) {
        long now = Instant.now().getEpochSecond();
        long exp = now + expirationSeconds;
        String payloadJson = "{"
                + "\"sub\":\"" + escaparJson(usuario.getEmail()) + "\","
                + "\"uid\":" + usuario.getId() + ","
                + "\"rol\":\"" + usuario.getRol().name() + "\","
                + "\"iat\":" + now + ","
                + "\"exp\":" + exp
                + "}";
        String payloadB64 = base64Url(payloadJson);
        String signingInput = HEADER_B64 + "." + payloadB64;
        String signatureB64 = firmar(signingInput);
        return signingInput + "." + signatureB64;
    }

    public JwtClaims validarToken(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        String[] partes = token.split("\\.");
        if (partes.length != 3) {
            return null;
        }
        String signingInput = partes[0] + "." + partes[1];
        String firmaEsperada = firmar(signingInput);
        if (!MessageDigest.isEqual(
                firmaEsperada.getBytes(StandardCharsets.UTF_8),
                partes[2].getBytes(StandardCharsets.UTF_8))) {
            return null;
        }

        try {
            String payload = new String(Base64.getUrlDecoder().decode(partes[1]), StandardCharsets.UTF_8);
            String sub = extraerString(payload, "sub");
            String rolStr = extraerString(payload, "rol");
            Long uid = extraerLong(payload, "uid");
            Long exp = extraerLong(payload, "exp");

            if (sub == null || rolStr == null || uid == null || exp == null) {
                return null;
            }
            if (Instant.now().getEpochSecond() > exp) {
                return null;
            }
            return new JwtClaims(uid, sub, RolUsuario.valueOf(rolStr));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private String firmar(String input) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secretBytes, "HmacSHA256"));
            byte[] raw = mac.doFinal(input.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("No se pudo firmar el token JWT", e);
        }
    }

    private static String base64Url(String text) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    private static String escaparJson(String valor) {
        return valor.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static String extraerString(String json, String clave) {
        Matcher m = STRING_CLAIM.matcher(json);
        while (m.find()) {
            if (clave.equals(m.group(1))) {
                return m.group(2);
            }
        }
        return null;
    }

    private static Long extraerLong(String json, String clave) {
        Matcher m = NUMBER_CLAIM.matcher(json);
        while (m.find()) {
            if (clave.equals(m.group(1))) {
                return Long.parseLong(m.group(2));
            }
        }
        return null;
    }

    public record JwtClaims(Long userId, String email, RolUsuario rol) {}
}
