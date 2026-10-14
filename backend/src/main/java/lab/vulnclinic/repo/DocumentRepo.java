package lab.vulnclinic.repo;

import lab.vulnclinic.model.DocumentRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DocumentRepo extends JpaRepository<DocumentRecord, Long> {
    List<DocumentRecord> findByPatientId(Long patientId);
}
