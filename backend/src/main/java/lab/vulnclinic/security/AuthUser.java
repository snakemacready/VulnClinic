package lab.vulnclinic.security;

public record AuthUser(Long id, String username, String role, boolean mfa, Long patientId) {
}
