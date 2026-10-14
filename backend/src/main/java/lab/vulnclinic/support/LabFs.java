package lab.vulnclinic.support;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.Deque;

@Component
public class LabFs {
    public static final String UPLOADS = "/app/uploads";
    private final Path jailRoot;

    public LabFs(@Value("${lab.data-dir:./data}") String dataDir) throws IOException {
        this.jailRoot = Paths.get(dataDir).toAbsolutePath().normalize().resolve("jail");
        seed();
    }

    /** Resolve a virtual absolute path inside the jail. Extra ".." at the root stay at the root, as on a real FS. */
    public Path chroot(String virtualPath) {
        Deque<String> stack = new ArrayDeque<>();
        for (String seg : virtualPath.split("/")) {
            if (seg.isEmpty() || seg.equals(".")) continue;
            if (seg.equals("..")) {
                if (!stack.isEmpty()) stack.removeLast();
            } else {
                stack.addLast(seg);
            }
        }
        Path p = jailRoot;
        for (String s : stack) p = p.resolve(s);
        return p;
    }

    public Path uploadsDir() {
        return chroot(UPLOADS);
    }

    private void write(String virtualPath, String content) throws IOException {
        Path p = chroot(virtualPath);
        Files.createDirectories(p.getParent());
        if (!Files.exists(p)) Files.writeString(p, content);
    }

    private void seed() throws IOException {
        write("/etc/passwd", "root:x:0:0:root:/root:/bin/bash\n"
                + "daemon:x:1:1:daemon:/usr/sbin:/usr/sbin/nologin\n"
                + "clinic:x:1001:1001:vulnclinic synthetic lab user:/app:/bin/sh\n");
        write("/etc/hostname", "vulnclinic-lab\n");
        write("/windows/win.ini", "; for 16-bit app support\n[fonts]\n[extensions]\n[mci extensions]\n[files]\n[Mail]\nMAPI=1\n");
        write("/app/config/application-secrets.txt", "SYNTHETIC LAB FILE\ndb.password=FAKE-LAB-PASSWORD-0001\nhl7.api.token=FAKE-LAB-TOKEN-0001\n");
        write(UPLOADS + "/welcome.txt", "Welcome to the VulnClinic patient portal. SYNTHETIC LAB FILE.\n");
        write(UPLOADS + "/consent-form-template.txt", "Consent to treatment (template). SYNTHETIC LAB FILE.\n");
        write(UPLOADS + "/lab-report-1001.txt", "Lab report 1001. Patient: synthetic. SYNTHETIC LAB FILE.\n");
    }
}
