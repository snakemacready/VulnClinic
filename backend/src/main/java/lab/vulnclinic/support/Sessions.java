package lab.vulnclinic.support;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class Sessions {
    private final Map<String, Long> sessions = new ConcurrentHashMap<>();

    public String create(Long userId) {
        String id = UUID.randomUUID().toString();
        sessions.put(id, userId);
        return id;
    }

    public Long userId(String sessionId) {
        return sessionId == null ? null : sessions.get(sessionId);
    }
}
