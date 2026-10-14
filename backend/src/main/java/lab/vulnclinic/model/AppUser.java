package lab.vulnclinic.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "app_users")
public class AppUser {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public Long id;

    @Column(unique = true)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public String username;

    @JsonIgnore
    public String passwordHash;

    public String role;
    public String fullName;
    public String email;
    public Long patientId;
    public String department;
    public boolean mfaEnabled;

    @JsonIgnore
    public String totpSecret;
    @JsonIgnore
    public String resetToken;
    @JsonIgnore
    public Long resetTokenCreatedAt;
}
