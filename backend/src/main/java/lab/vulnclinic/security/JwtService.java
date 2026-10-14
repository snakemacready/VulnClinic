package lab.vulnclinic.security;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lab.vulnclinic.model.AppUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class JwtService {
    private final ObjectMapper om = new ObjectMapper();
    private final String secret;
    private final long ttl;

    public JwtService(@Value("${lab.jwt.secret}") String secret, @Value("${lab.jwt.ttl-seconds}") long ttl) {
        this.secret = secret;
        this.ttl = ttl;
    }

    public String issue(AppUser u, boolean mfa) {
        try {
            long now = Instant.now().getEpochSecond();
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("sub", u.id);
            payload.put("username", u.username);
            payload.put("mfa", mfa);
            payload.put("iat", now);
            payload.put("exp", now + ttl);
            String h = b64("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
            String p = b64(om.writeValueAsBytes(payload));
            return h + "." + p + "." + b64(hmac(h + "." + p));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** Returns the claims, or null if the token is malformed, forged or expired. */
    public Map<String, Object> verify(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) return null;
            byte[] expected = hmac(parts[0] + "." + parts[1]);
            byte[] given = Base64.getUrlDecoder().decode(parts[2]);
            if (!MessageDigest.isEqual(expected, given)) return null;
            Map<String, Object> claims = om.readValue(Base64.getUrlDecoder().decode(parts[1]),
                    new TypeReference<Map<String, Object>>() {
                    });
            long exp = ((Number) claims.get("exp")).longValue();
            if (exp < Instant.now().getEpochSecond()) return null;
            return claims;
        } catch (Exception e) {
            return null;
        }
    }

    private byte[] hmac(String data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
    }

    private static String b64(byte[] b) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }
}
