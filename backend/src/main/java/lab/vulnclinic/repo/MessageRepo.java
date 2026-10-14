package lab.vulnclinic.repo;

import lab.vulnclinic.model.Message;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MessageRepo extends JpaRepository<Message, Long> {
    List<Message> findByPatientId(Long patientId);
}
