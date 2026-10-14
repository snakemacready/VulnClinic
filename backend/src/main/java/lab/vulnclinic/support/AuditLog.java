package lab.vulnclinic.support;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Component
public class AuditLog {
    private final List<String> entries = new ArrayList<>();

    public synchronized void add(String message) {
        entries.add(Instant.now() + " " + message);
        if (entries.size() > 1000) entries.remove(0);
    }

    public synchronized List<String> all() {
        return new ArrayList<>(entries);
    }
}
