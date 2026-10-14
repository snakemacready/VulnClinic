package lab.vulnclinic;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * INTENTIONALLY VULNERABLE. For DAST tool evaluation in an isolated lab only.
 * All patient data is synthetic. Never deploy this, never expose it to a real network.
 */
@SpringBootApplication
public class VulnClinicApplication {
    public static void main(String[] args) {
        SpringApplication.run(VulnClinicApplication.class, args);
    }
}
