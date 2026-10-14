package lab.vulnclinic.web;

import jakarta.servlet.http.HttpServletRequest;
import lab.vulnclinic.model.Patient;
import lab.vulnclinic.repo.PatientRepo;
import lab.vulnclinic.security.AuthContext;
import lab.vulnclinic.security.AuthUser;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/patients")
public class PatientController {
    private final PatientRepo patients;
    private final AuthContext auth;
    private final JdbcTemplate jdbc;

    public PatientController(PatientRepo patients, AuthContext auth, JdbcTemplate jdbc) {
        this.patients = patients;
        this.auth = auth;
        this.jdbc = jdbc;
    }

    private static Patient map(ResultSet rs, int rowNum) throws SQLException {
        Patient p = new Patient();
        p.id = rs.getLong("id");
        p.mrn = rs.getString("mrn");
        p.firstName = rs.getString("first_name");
        p.lastName = rs.getString("last_name");
        p.dob = rs.getString("dob");
        p.ssn = rs.getString("ssn");
        p.phone = rs.getString("phone");
        p.email = rs.getString("email");
        p.address = rs.getString("address");
        p.insuranceId = rs.getString("insurance_id");
        p.department = rs.getString("department");
        p.primaryDoctorId = rs.getLong("primary_doctor_id");
        p.allergies = rs.getString("allergies");
        p.notes = rs.getString("notes");
        return p;
    }

    @GetMapping
    public List<Patient> list(HttpServletRequest r,
                              @RequestParam(defaultValue = "0") int page,
                              @RequestParam(defaultValue = "20") int size) {
        auth.require(r, AuthContext.STAFF);
        return patients.findAll(PageRequest.of(page, size)).getContent();
    }

    @GetMapping("/me")
    public Patient me(HttpServletRequest r) {
        AuthUser u = auth.require(r, "PATIENT");
        return patients.findById(u.patientId()).orElseThrow(() -> new ApiException(404, "Not found"));
    }

    @GetMapping("/{id}")
    public Patient get(HttpServletRequest r, @PathVariable Long id) {
        AuthUser u = auth.current(r);
        auth.checkPatientAccess(u, id);
        return patients.findById(id).orElseThrow(() -> new ApiException(404, "Not found"));
    }

    @GetMapping("/search")
    public List<Patient> search(HttpServletRequest r,
                                @RequestParam(defaultValue = "") String name,
                                @RequestParam(required = false) String dob) {
        auth.require(r, AuthContext.STAFF);
        String sql = "SELECT * FROM patients WHERE last_name ILIKE '%" + name + "%'";
        List<Object> args = new ArrayList<>();
        if (dob != null && !dob.isBlank()) {
            sql += " AND dob = ?";
            args.add(dob);
        }
        return jdbc.query(sql, PatientController::map, args.toArray());
    }

    @GetMapping("/search-by-mrn")
    public List<Patient> searchByMrn(HttpServletRequest r, @RequestParam String mrn) {
        auth.require(r, AuthContext.STAFF);
        return patients.findByMrn(mrn);
    }
}
