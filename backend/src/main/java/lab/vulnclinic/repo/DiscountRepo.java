package lab.vulnclinic.repo;

import lab.vulnclinic.model.DiscountCode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DiscountRepo extends JpaRepository<DiscountCode, Long> {
    Optional<DiscountCode> findByCode(String code);
}
