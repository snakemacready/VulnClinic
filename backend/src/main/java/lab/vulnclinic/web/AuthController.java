package lab.vulnclinic.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lab.vulnclinic.model.AppUser;
import lab.vulnclinic.repo.AppUserRepo;
import lab.vulnclinic.security.AuthContext;
import lab.vulnclinic.security.AuthUser;
import lab.vulnclinic.security.Hash;
import lab.vulnclinic.security.JwtService;
import lab.vulnclinic.security.Totp;
import lab.vulnclinic.support.AuditLog;
import lab.vulnclinic.support.Sessions;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AppUserRepo users;
    private final JwtService jwt;
    private final AuthContext auth;
    private final Sessions sessions;
    private final AuditLog audit;
    private final Map<String, int[]> pwChangeFailures = new ConcurrentHashMap<>();

    public AuthController(AppUserRepo users, JwtService jwt, AuthContext auth, Sessions sessions, AuditLog audit) {
        this.users = users;
        this.jwt = jwt;
        this.auth = auth;
        this.sessions = sessions;
        this.audit = audit;
    }

    public record LoginReq(String username, String password) {
    }

    public record MfaReq(String code) {
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody LoginReq req, HttpServletResponse resp) {
        AppUser u = users.findByUsername(req.username()).orElseThrow(() -> new ApiException(404, "Unknown user"));
        if (!u.passwordHash.equals(Hash.sha256(req.password() == null ? "" : req.password()))) {
            audit.add("login failed for " + u.username);
            throw new ApiException(401, "Wrong password");
        }
        boolean mfaRequired = u.mfaEnabled;
        String token = jwt.issue(u, !mfaRequired);
        resp.addHeader("Set-Cookie", "clinic_session=" + sessions.create(u.id) + "; Path=/");
        audit.add("login ok for " + u.username + (mfaRequired ? " (mfa pending)" : ""));
        Map<String, Object> out = new HashMap<>();
        out.put("token", token);
        out.put("mfaRequired", mfaRequired);
        out.put("role", u.role);
        out.put("userId", u.id);
        out.put("patientId", u.patientId);
        return out;
    }

    @PostMapping("/mfa/verify")
    public Map<String, Object> verifyMfa(HttpServletRequest r, @RequestBody MfaReq req) {
        AuthUser au = auth.current(r);
        AppUser u = users.findById(au.id()).orElseThrow(() -> new ApiException(401, "Unknown user"));
        if (!Totp.verify(u.totpSecret, req.code())) throw new ApiException(401, "Invalid code");
        audit.add("mfa ok for " + u.username);
        Map<String, Object> out = new HashMap<>();
        out.put("token", jwt.issue(u, true));
        return out;
    }

    @PostMapping("/forgot-password")
    public Map<String, Object> forgot(@RequestBody Map<String, String> body) {
        users.findByUsername(body.get("username")).ifPresent(u -> {
            long now = Instant.now().getEpochSecond();
            u.resetToken = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString((u.username + ":" + now).getBytes(StandardCharsets.UTF_8));
            u.resetTokenCreatedAt = now;
            users.save(u);
            audit.add("password reset requested for " + u.username);
        });
        Map<String, Object> out = new HashMap<>();
        out.put("message", "If the account exists, a reset link has been sent.");
        return out;
    }

    @PostMapping("/reset-password")
    public Map<String, Object> reset(@RequestBody Map<String, String> body) {
        String token = body.get("token");
        String newPassword = body.get("newPassword");
        if (token == null || newPassword == null) throw new ApiException(400, "token and newPassword required");
        String decoded;
        try {
            decoded = new String(Base64.getUrlDecoder().decode(token), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            throw new ApiException(400, "Invalid token");
        }
        String username = decoded.contains(":") ? decoded.substring(0, decoded.indexOf(':')) : decoded;
        AppUser u = users.findByUsername(username).orElseThrow(() -> new ApiException(400, "Invalid token"));
        if (!token.equals(u.resetToken)) throw new ApiException(400, "Invalid token");
        u.passwordHash = Hash.sha256(newPassword);
        users.save(u);
        audit.add("password reset completed for " + u.username);
        Map<String, Object> out = new HashMap<>();
        out.put("message", "Password updated");
        return out;
    }

    public record ChangePwReq(String currentPassword, String newPassword) {
    }

    @PostMapping("/change-password")
    public Map<String, Object> changePassword(HttpServletRequest r, @RequestBody ChangePwReq req) {
        AuthUser au = auth.current(r);
        int[] state = pwChangeFailures.computeIfAbsent(au.username(), k -> new int[]{0, 0});
        long now = Instant.now().getEpochSecond();
        if (state[0] >= 5 && now - state[1] < 900) throw new ApiException(429, "Too many attempts. Try again later.");
        AppUser u = users.findById(au.id()).orElseThrow(() -> new ApiException(401, "Unknown user"));
        if (req.currentPassword() == null || !u.passwordHash.equals(Hash.sha256(req.currentPassword()))) {
            state[0]++;
            state[1] = (int) now;
            throw new ApiException(403, "Current password is incorrect");
        }
        if (req.newPassword() == null || req.newPassword().length() < 10) {
            throw new ApiException(400, "New password must be at least 10 characters");
        }
        state[0] = 0;
        u.passwordHash = Hash.sha256(req.newPassword());
        users.save(u);
        Map<String, Object> out = new HashMap<>();
        out.put("message", "Password changed");
        return out;
    }

    @GetMapping("/redirect")
    public ResponseEntity<Void> redirect(@RequestParam String next) {
        return ResponseEntity.status(302).header("Location", next).build();
    }
}
