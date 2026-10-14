package lab.vulnclinic.repo;

import lab.vulnclinic.model.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InvoiceRepo extends JpaRepository<Invoice, Long> {
    List<Invoice> findByPatientId(Long patientId);
}
