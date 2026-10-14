package lab.vulnclinic.repo;

import lab.vulnclinic.model.LabResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LabResultRepo extends JpaRepository<LabResult, Long> {
    List<LabResult> findByPatientId(Long patientId);
}
