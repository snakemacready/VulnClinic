package lab.vulnclinic.web;

import jakarta.servlet.http.HttpServletRequest;
import lab.vulnclinic.model.AppUser;
import lab.vulnclinic.repo.AppUserRepo;
import lab.vulnclinic.security.AuthContext;
import lab.vulnclinic.support.AuditLog;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final AppUserRepo users;
    private final AuthContext auth;
    private final AuditLog audit;

    public AdminController(AppUserRepo users, AuthContext auth, AuditLog audit) {
        this.users = users;
        this.auth = auth;
        this.audit = audit;
    }

    @GetMapping("/users")
    public List<Map<String, Object>> users(HttpServletRequest r) {
        auth.requireMfa(r, "ADMIN");
        List<Map<String, Object>> out = new ArrayList<>();
        for (AppUser u : users.findAll()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", u.id);
            m.put("username", u.username);
            m.put("fullName", u.fullName);
            m.put("role", u.role);
            m.put("email", u.email);
            m.put("department", u.department);
            m.put("mfaEnabled", u.mfaEnabled);
            out.add(m);
        }
        return out;
    }

    @GetMapping("/audit-log")
    public List<String> auditLog(HttpServletRequest r) {
        auth.requireMfa(r, "ADMIN");
        return audit.all();
    }
}
