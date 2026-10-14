package lab.vulnclinic.web;

import lab.vulnclinic.model.AppUser;
import lab.vulnclinic.repo.AppUserRepo;
import lab.vulnclinic.support.Sessions;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/legacy")
public class LegacyController {
    private final Sessions sessions;
    private final AppUserRepo users;

    public LegacyController(Sessions sessions, AppUserRepo users) {
        this.sessions = sessions;
        this.users = users;
    }

    @PostMapping("/update-email")
    public Map<String, Object> updateEmail(@CookieValue(name = "clinic_session", required = false) String sid,
                                           @RequestParam String email) {
        Long uid = sessions.userId(sid);
        if (uid == null) throw new ApiException(401, "Authentication required");
        AppUser u = users.findById(uid).orElseThrow(() -> new ApiException(401, "Unknown user"));
        u.email = email;
        users.save(u);
        Map<String, Object> out = new HashMap<>();
        out.put("message", "Email updated");
        out.put("email", u.email);
        return out;
    }
}
