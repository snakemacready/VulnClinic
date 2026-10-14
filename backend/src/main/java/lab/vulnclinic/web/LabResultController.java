package lab.vulnclinic.web;

import jakarta.servlet.http.HttpServletRequest;
import lab.vulnclinic.model.LabResult;
import lab.vulnclinic.repo.LabResultRepo;
import lab.vulnclinic.security.AuthContext;
import lab.vulnclinic.security.AuthUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class LabResultController {
    private final LabResultRepo repo;
    private final AuthContext auth;

    public LabResultController(LabResultRepo repo, AuthContext auth) {
        this.repo = repo;
        this.auth = auth;
    }

    @GetMapping("/api/patients/{id}/lab-results")
    public List<LabResult> forPatient(HttpServletRequest r, @PathVariable Long id) {
        AuthUser u = auth.current(r);
        auth.checkPatientAccess(u, id);
        return repo.findByPatientId(id);
    }

    @GetMapping("/api/lab-results/{id}")
    public LabResult get(HttpServletRequest r, @PathVariable Long id) {
        auth.current(r);
        return repo.findById(id).orElseThrow(() -> new ApiException(404, "Not found"));
    }

    @PostMapping("/api/lab-results/{id}/release")
    public LabResult release(HttpServletRequest r, @PathVariable Long id) {
        AuthUser u = auth.require(r, "DOCTOR");
        LabResult lr = repo.findById(id).orElseThrow(() -> new ApiException(404, "Not found"));
        lr.status = "RELEASED";
        lr.reviewedBy = u.id();
        return repo.save(lr);
    }
}
