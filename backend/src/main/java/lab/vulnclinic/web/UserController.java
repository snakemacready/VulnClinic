package lab.vulnclinic.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import lab.vulnclinic.model.AppUser;
import lab.vulnclinic.repo.AppUserRepo;
import lab.vulnclinic.security.AuthContext;
import lab.vulnclinic.security.AuthUser;
import lab.vulnclinic.support.AuditLog;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
public class UserController {
    private static final Set<String> ROLES = Set.of("PATIENT", "NURSE", "DOCTOR", "BILLING", "ADMIN", "SERVICE");

    private final AppUserRepo users;
    private final AuthContext auth;
    private final ObjectMapper mapper;
    private final AuditLog audit;

    public UserController(AppUserRepo users, AuthContext auth, ObjectMapper mapper, AuditLog audit) {
        this.users = users;
        this.auth = auth;
        this.mapper = mapper;
        this.audit = audit;
    }

    private Map<String, Object> profile(AppUser u, boolean mfa) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.id);
        m.put("username", u.username);
        m.put("fullName", u.fullName);
        m.put("role", u.role);
        m.put("email", u.email);
        m.put("patientId", u.patientId);
        m.put("department", u.department);
        m.put("mfaEnabled", u.mfaEnabled);
        m.put("mfaVerified", mfa);
        return m;
    }

    @GetMapping("/api/users/me")
    public Map<String, Object> me(HttpServletRequest r) {
        AuthUser au = auth.current(r);
        return profile(users.findById(au.id()).orElseThrow(() -> new ApiException(401, "Unknown user")), au.mfa());
    }

    @PutMapping("/api/users/me")
    public Map<String, Object> updateMe(HttpServletRequest r, @RequestBody Map<String, Object> body) throws Exception {
        AuthUser au = auth.current(r);
        AppUser u = users.findById(au.id()).orElseThrow(() -> new ApiException(401, "Unknown user"));
        mapper.readerForUpdating(u).readValue(mapper.writeValueAsString(body));
        users.save(u);
        audit.add("profile updated for " + u.username);
        return profile(u, au.mfa());
    }

    @PatchMapping("/api/users/{id}/role")
    public Map<String, Object> setRole(HttpServletRequest r, @PathVariable Long id, @RequestBody Map<String, String> body) {
        AuthUser au = auth.current(r);
        String role = body.get("role");
        if (role == null || !ROLES.contains(role)) throw new ApiException(400, "Invalid role");
        AppUser u = users.findById(id).orElseThrow(() -> new ApiException(404, "Not found"));
        u.role = role;
        users.save(u);
        audit.add(au.username() + " set role of " + u.username + " to " + role);
        return profile(u, false);
    }

    @GetMapping("/api/staff")
    public List<Map<String, Object>> staff(HttpServletRequest r) {
        auth.current(r);
        List<Map<String, Object>> out = new ArrayList<>();
        for (AppUser u : users.findAll()) {
            if ("PATIENT".equals(u.role)) continue;
            Map<String, Object> m = new HashMap<>();
            m.put("id", u.id);
            m.put("username", u.username);
            m.put("fullName", u.fullName);
            m.put("role", u.role);
            m.put("department", u.department);
            m.put("email", u.email);
            m.put("passwordHash", u.passwordHash);
            out.add(m);
        }
        return out;
    }
}
