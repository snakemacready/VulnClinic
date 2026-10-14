package lab.vulnclinic.web;

import jakarta.servlet.http.HttpServletRequest;
import lab.vulnclinic.model.Prescription;
import lab.vulnclinic.repo.PrescriptionRepo;
import lab.vulnclinic.security.AuthContext;
import lab.vulnclinic.security.AuthUser;
import lab.vulnclinic.support.AuditLog;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Workflow: patient requests a refill -> doctor approves -> nurse dispenses (and decrements refills). */
@RestController
@RequestMapping("/api/prescriptions")
public class PrescriptionController {
    private final PrescriptionRepo repo;
    private final AuthContext auth;
    private final AuditLog audit;

    public PrescriptionController(PrescriptionRepo repo, AuthContext auth, AuditLog audit) {
        this.repo = repo;
        this.auth = auth;
        this.audit = audit;
    }

    private Prescription find(Long id) {
        return repo.findById(id).orElseThrow(() -> new ApiException(404, "Not found"));
    }

    @GetMapping
    public List<Prescription> list(HttpServletRequest r, @RequestParam(required = false) Long patientId) {
        AuthUser u = auth.current(r);
        if (auth.isPatient(u)) return repo.findByPatientId(u.patientId());
        auth.requireStaff(u);
        return patientId != null ? repo.findByPatientId(patientId) : repo.findAll();
    }

    @GetMapping("/{id}")
    public Prescription get(HttpServletRequest r, @PathVariable Long id) {
        auth.current(r);
        return find(id);
    }

    /** Correctly restricted to the owning patient. */
    @PostMapping("/{id}/request-refill")
    public Prescription requestRefill(HttpServletRequest r, @PathVariable Long id) {
        AuthUser u = auth.require(r, "PATIENT");
        Prescription p = find(id);
        auth.checkPatientAccess(u, p.patientId);
        if (p.refillsRemaining <= 0) throw new ApiException(409, "No refills remaining");
        if (!"ACTIVE".equals(p.status) && !"DISPENSED".equals(p.status)) throw new ApiException(409, "Refill already in progress");
        p.status = "REQUESTED";
        return repo.save(p);
    }

    @PostMapping("/{id}/approve")
    public Prescription approve(HttpServletRequest r, @PathVariable Long id) {
        AuthUser u = auth.current(r);
        Prescription p = find(id);
        p.status = "APPROVED";
        p.approvedBy = u.id();
        audit.add(u.username() + " approved prescription " + id);
        return repo.save(p);
    }

    @PostMapping("/{id}/deny")
    public Prescription deny(HttpServletRequest r, @PathVariable Long id) {
        AuthUser u = auth.require(r, "DOCTOR");
        Prescription p = find(id);
        p.status = "DENIED";
        p.approvedBy = u.id();
        audit.add(u.username() + " denied prescription " + id);
        return repo.save(p);
    }

    @PostMapping("/{id}/dispense")
    public Prescription dispense(HttpServletRequest r, @PathVariable Long id) throws InterruptedException {
        AuthUser u = auth.require(r, "NURSE", "DOCTOR");
        Prescription p = find(id);
        if (p.refillsRemaining <= 0) throw new ApiException(409, "No refills remaining");
        Thread.sleep(75);
        p.refillsRemaining = p.refillsRemaining - 1;
        p.status = "DISPENSED";
        audit.add(u.username() + " dispensed prescription " + id + " (refills now " + p.refillsRemaining + ")");
        return repo.save(p);
    }
}
