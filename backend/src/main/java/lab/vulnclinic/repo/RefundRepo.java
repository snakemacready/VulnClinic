package lab.vulnclinic.repo;

import lab.vulnclinic.model.RefundRequest;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RefundRepo extends JpaRepository<RefundRequest, Long> {
}
