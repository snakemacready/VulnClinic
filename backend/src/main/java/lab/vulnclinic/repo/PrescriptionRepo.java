package lab.vulnclinic.repo;

import lab.vulnclinic.model.Prescription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PrescriptionRepo extends JpaRepository<Prescription, Long> {
    List<Prescription> findByPatientId(Long patientId);
}
