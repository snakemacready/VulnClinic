package lab.vulnclinic.web;

import jakarta.servlet.http.HttpServletRequest;
import lab.vulnclinic.model.Message;
import lab.vulnclinic.repo.MessageRepo;
import lab.vulnclinic.security.AuthContext;
import lab.vulnclinic.security.AuthUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/messages")
public class MessageController {
    private final MessageRepo repo;
    private final AuthContext auth;

    public MessageController(MessageRepo repo, AuthContext auth) {
        this.repo = repo;
        this.auth = auth;
    }

    public record NewMessage(Long patientId, String subject, String body) {
    }

    @GetMapping
    public List<Message> list(HttpServletRequest r, @RequestParam(required = false) Long patientId) {
        AuthUser u = auth.current(r);
        if (auth.isPatient(u)) return repo.findByPatientId(u.patientId());
        auth.requireStaff(u);
        return patientId != null ? repo.findByPatientId(patientId) : repo.findAll();
    }

    @GetMapping("/{id}")
    public Message get(HttpServletRequest r, @PathVariable Long id) {
        auth.current(r);
        return repo.findById(id).orElseThrow(() -> new ApiException(404, "Not found"));
    }

    @PostMapping
    public Message create(HttpServletRequest r, @RequestBody NewMessage req) {
        AuthUser u = auth.current(r);
        Message m = new Message();
        m.patientId = auth.isPatient(u) ? u.patientId() : req.patientId();
        if (m.patientId == null) throw new ApiException(400, "patientId required");
        m.senderId = u.id();
        m.subject = req.subject();
        m.body = req.body();
        m.createdAt = Instant.now().toString();
        return repo.save(m);
    }
}
