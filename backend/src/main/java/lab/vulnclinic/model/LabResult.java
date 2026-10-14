package lab.vulnclinic.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Status: PENDING_REVIEW (doctor has not reviewed) or RELEASED (visible to the patient). */
@Entity
@Table(name = "lab_results")
public class LabResult {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public Long patientId;
    public String testName;
    public String resultValue;
    public String units;
    public String status;
    public Long reviewedBy;
}
