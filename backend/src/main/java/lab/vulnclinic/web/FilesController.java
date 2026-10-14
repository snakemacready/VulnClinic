package lab.vulnclinic.web;

import lab.vulnclinic.support.LabFs;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

@RestController
public class FilesController {
    private final LabFs fs;

    public FilesController(LabFs fs) {
        this.fs = fs;
    }

    @GetMapping(value = {"/files", "/files/"}, produces = MediaType.TEXT_HTML_VALUE)
    public String list() throws IOException {
        StringBuilder sb = new StringBuilder("<html><head><title>Index of /files/</title></head><body><h1>Index of /files/</h1><ul>");
        try (Stream<Path> s = Files.list(fs.uploadsDir())) {
            s.sorted().forEach(p -> {
                String n = p.getFileName().toString();
                sb.append("<li><a href=\"/files/").append(n).append("\">").append(n).append("</a></li>");
            });
        }
        return sb.append("</ul></body></html>").toString();
    }

    @GetMapping("/files/{name}")
    public ResponseEntity<byte[]> get(@PathVariable String name) throws IOException {
        Path p = fs.chroot(LabFs.UPLOADS + "/" + name);
        if (!Files.isRegularFile(p)) throw new ApiException(404, "Not found");
        return ResponseEntity.ok().contentType(MediaType.TEXT_PLAIN).body(Files.readAllBytes(p));
    }
}
