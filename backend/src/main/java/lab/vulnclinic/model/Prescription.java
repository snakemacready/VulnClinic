package lab.vulnclinic.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Status flow: ACTIVE/DISPENSED -> REQUESTED (patient) -> APPROVED (doctor) -> DISPENSED (nurse). Or DENIED. */
@Entity
@Table(name = "prescriptions")
public class Prescription {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public Long patientId;
    public Long doctorId;
    public String drug;
    public String dosage;
    public String status;
    public int refillsRemaining;
    public Long approvedBy;
}
