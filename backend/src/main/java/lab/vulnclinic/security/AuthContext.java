package lab.vulnclinic.security;

import jakarta.servlet.http.HttpServletRequest;
import lab.vulnclinic.model.AppUser;
import lab.vulnclinic.repo.AppUserRepo;
import lab.vulnclinic.web.ApiException;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Central place for authentication and the (correct) authorization helpers.
 * The role is read from the database on every request, so role changes take effect immediately.
 */
@Component
public class AuthContext {
    public static final String[] STAFF = {"NURSE", "DOCTOR", "BILLING", "ADMIN"};
    private static final List<String> STAFF_LIST = Arrays.asList(STAFF);

    private final JwtService jwt;
    private final AppUserRepo users;

    public AuthContext(JwtService jwt, AppUserRepo users) {
        this.jwt = jwt;
        this.users = users;
    }

    /** Any authenticated user (MFA state is carried on the result but NOT enforced here). */
    public AuthUser current(HttpServletRequest req) {
        String h = req.getHeader("Authorization");
        if (h == null || !h.startsWith("Bearer ")) throw new ApiException(401, "Authentication required");
        Map<String, Object> claims = jwt.verify(h.substring(7));
        if (claims == null) throw new ApiException(401, "Invalid or expired token");
        Long uid = ((Number) claims.get("sub")).longValue();
        boolean mfa = Boolean.TRUE.equals(claims.get("mfa"));
        AppUser u = users.findById(uid).orElseThrow(() -> new ApiException(401, "Unknown user"));
        return new AuthUser(u.id, u.username, u.role, mfa, u.patientId);
    }

    public AuthUser require(HttpServletRequest req, String... roles) {
        AuthUser u = current(req);
        if (!Arrays.asList(roles).contains(u.role())) throw new ApiException(403, "Forbidden");
        return u;
    }

    /** Role check AND a completed second factor. */
    public AuthUser requireMfa(HttpServletRequest req, String... roles) {
        AuthUser u = require(req, roles);
        if (!u.mfa()) throw new ApiException(403, "MFA required");
        return u;
    }

    public boolean isPatient(AuthUser u) {
        return "PATIENT".equals(u.role());
    }

    public void requireStaff(AuthUser u) {
        if (!STAFF_LIST.contains(u.role())) throw new ApiException(403, "Forbidden");
    }

    public void checkPatientAccess(AuthUser u, Long patientId) {
        if (isPatient(u)) {
            if (!Objects.equals(u.patientId(), patientId)) throw new ApiException(403, "Forbidden");
        } else {
            requireStaff(u);
        }
    }
}
