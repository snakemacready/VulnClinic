package lab.vulnclinic.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** SYNTHETIC patient record. SSNs use the invalid 9xx range; emails use the reserved .test TLD. */
@Entity
@Table(name = "patients")
public class Patient {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public String mrn;
    public String firstName;
    public String lastName;
    public String dob;
    public String ssn;
    public String phone;
    public String email;
    public String address;
    public String insuranceId;
    public String department;
    public Long primaryDoctorId;
    public String allergies;
    @Column(length = 1000)
    public String notes;
}
