package lab.vulnclinic.web;

import jakarta.servlet.http.HttpServletRequest;
import lab.vulnclinic.model.Appointment;
import lab.vulnclinic.repo.AppointmentRepo;
import lab.vulnclinic.security.AuthContext;
import lab.vulnclinic.security.AuthUser;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {
    private final AppointmentRepo repo;
    private final AuthContext auth;

    public AppointmentController(AppointmentRepo repo, AuthContext auth) {
        this.repo = repo;
        this.auth = auth;
    }

    public record CreateReq(Long patientId, Long doctorId, String startTime, String reason) {
    }

    public record UpdateReq(String startTime, String reason, String status) {
    }

    @GetMapping
    public List<Appointment> list(HttpServletRequest r, @RequestParam(required = false) Long patientId) {
        AuthUser u = auth.current(r);
        if (auth.isPatient(u)) return repo.findByPatientId(u.patientId());
        auth.requireStaff(u);
        return patientId != null ? repo.findByPatientId(patientId) : repo.findAll();
    }

    @GetMapping("/{id}")
    public Appointment get(HttpServletRequest r, @PathVariable Long id) {
        AuthUser u = auth.current(r);
        Appointment a = repo.findById(id).orElseThrow(() -> new ApiException(404, "Not found"));
        auth.checkPatientAccess(u, a.patientId);
        return a;
    }

    @PostMapping
    public Appointment create(HttpServletRequest r, @RequestBody CreateReq req) {
        AuthUser u = auth.current(r);
        Appointment a = new Appointment();
        a.patientId = auth.isPatient(u) ? u.patientId() : req.patientId();
        if (a.patientId == null) throw new ApiException(400, "patientId required");
        a.doctorId = req.doctorId();
        a.startTime = req.startTime();
        a.reason = req.reason();
        a.status = "BOOKED";
        return repo.save(a);
    }

    @PutMapping("/{id}")
    public Appointment update(HttpServletRequest r, @PathVariable Long id, @RequestBody UpdateReq req) {
        auth.current(r);
        Appointment a = repo.findById(id).orElseThrow(() -> new ApiException(404, "Not found"));
        if (req.startTime() != null) a.startTime = req.startTime();
        if (req.reason() != null) a.reason = req.reason();
        if (req.status() != null) a.status = req.status();
        return repo.save(a);
    }

    @DeleteMapping("/{id}")
    public Appointment cancel(HttpServletRequest r, @PathVariable Long id) {
        AuthUser u = auth.current(r);
        Appointment a = repo.findById(id).orElseThrow(() -> new ApiException(404, "Not found"));
        auth.checkPatientAccess(u, a.patientId);
        a.status = "CANCELLED";
        return repo.save(a);
    }
}
