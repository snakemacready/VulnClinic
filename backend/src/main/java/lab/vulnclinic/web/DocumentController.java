package lab.vulnclinic.web;

import jakarta.servlet.http.HttpServletRequest;
import lab.vulnclinic.model.DocumentRecord;
import lab.vulnclinic.repo.DocumentRepo;
import lab.vulnclinic.security.AuthContext;
import lab.vulnclinic.security.AuthUser;
import lab.vulnclinic.support.LabFs;
import lab.vulnclinic.support.OutboundGuard;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;
import org.xml.sax.EntityResolver;
import org.xml.sax.InputSource;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {
    private static final String[] IMPORT_ROLES = {"NURSE", "DOCTOR", "ADMIN"};
    private static final String[] HL7_ROLES = {"NURSE", "DOCTOR", "ADMIN", "SERVICE"};

    private final DocumentRepo repo;
    private final AuthContext auth;
    private final LabFs fs;
    private final OutboundGuard guard;

    public DocumentController(DocumentRepo repo, AuthContext auth, LabFs fs, OutboundGuard guard) {
        this.repo = repo;
        this.auth = auth;
        this.fs = fs;
        this.guard = guard;
    }

    public record ImportReq(String url) {
    }

    @GetMapping
    public List<DocumentRecord> list(HttpServletRequest r, @RequestParam(required = false) Long patientId) {
        AuthUser u = auth.current(r);
        if (auth.isPatient(u)) return repo.findByPatientId(u.patientId());
        auth.requireStaff(u);
        return patientId != null ? repo.findByPatientId(patientId) : repo.findAll();
    }

    @PostMapping("/import-url")
    public Map<String, Object> importUrl(HttpServletRequest r, @RequestBody ImportReq req) throws Exception {
        auth.require(r, IMPORT_ROLES);
        URI uri = parse(req.url());
        if (!guard.allowed(uri)) throw new ApiException(400, "Target not permitted");
        return fetch(uri);
    }

    @PostMapping("/import-partner")
    public Map<String, Object> importPartner(HttpServletRequest r, @RequestBody ImportReq req) throws Exception {
        auth.require(r, IMPORT_ROLES);
        URI uri = parse(req.url());
        if (!"https".equalsIgnoreCase(uri.getScheme()) || !"records.partner.example.test".equalsIgnoreCase(uri.getHost())) {
            throw new ApiException(403, "Host is not on the import allow-list");
        }
        return fetch(uri);
    }

    @GetMapping("/download")
    public ResponseEntity<byte[]> download(HttpServletRequest r, @RequestParam String file) throws IOException {
        auth.current(r);
        String cleaned = file.replace("../", "");
        Path p = fs.chroot(LabFs.UPLOADS + "/" + cleaned);
        if (!Files.isRegularFile(p)) throw new ApiException(404, "Not found");
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM).body(Files.readAllBytes(p));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> downloadById(HttpServletRequest r, @PathVariable Long id) throws IOException {
        AuthUser u = auth.current(r);
        DocumentRecord d = repo.findById(id).orElseThrow(() -> new ApiException(404, "Not found"));
        auth.checkPatientAccess(u, d.patientId);
        Path p = fs.chroot(LabFs.UPLOADS + "/" + d.filename);
        if (!Files.isRegularFile(p)) throw new ApiException(404, "Not found");
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM).body(Files.readAllBytes(p));
    }

    @PostMapping(value = "/hl7-import", consumes = {"application/xml", "text/xml"})
    public Map<String, Object> hl7Import(HttpServletRequest r, @RequestBody String xml) throws Exception {
        auth.require(r, HL7_ROLES);
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", false);
        f.setFeature("http://xml.org/sax/features/external-general-entities", true);
        f.setFeature("http://xml.org/sax/features/external-parameter-entities", true);
        f.setExpandEntityReferences(true);
        DocumentBuilder b = f.newDocumentBuilder();
        b.setEntityResolver(labResolver());
        return extract(b.parse(new InputSource(new StringReader(xml))));
    }

    @PostMapping(value = "/hl7-validate", consumes = {"application/xml", "text/xml"})
    public Map<String, Object> hl7Validate(HttpServletRequest r, @RequestBody String xml) throws Exception {
        auth.require(r, HL7_ROLES);
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        f.setXIncludeAware(false);
        f.setExpandEntityReferences(false);
        return extract(f.newDocumentBuilder().parse(new InputSource(new StringReader(xml))));
    }

    private EntityResolver labResolver() {
        return (publicId, systemId) -> {
            try {
                URI u = new URI(systemId);
                if ("file".equalsIgnoreCase(u.getScheme())) {
                    Path p = fs.chroot(u.getPath() == null ? "/" : u.getPath());
                    if (Files.isRegularFile(p)) return new InputSource(new ByteArrayInputStream(Files.readAllBytes(p)));
                    return new InputSource(new StringReader(""));
                }
                if (guard.allowed(u)) return null;
            } catch (Exception ignored) {
                // fall through to the empty source
            }
            return new InputSource(new StringReader(""));
        };
    }

    private static Map<String, Object> extract(Document d) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("mrn", text(d, "mrn"));
        out.put("name", text(d, "name"));
        out.put("note", text(d, "note"));
        return out;
    }

    private static String text(Document d, String tag) {
        NodeList nl = d.getElementsByTagName(tag);
        return nl.getLength() == 0 ? "" : nl.item(0).getTextContent();
    }

    private static URI parse(String url) {
        try {
            if (url == null) throw new IllegalArgumentException();
            return new URI(url);
        } catch (Exception e) {
            throw new ApiException(400, "Invalid URL");
        }
    }

    private static Map<String, Object> fetch(URI uri) throws IOException {
        HttpURLConnection c = (HttpURLConnection) uri.toURL().openConnection();
        c.setInstanceFollowRedirects(false);
        c.setConnectTimeout(3000);
        c.setReadTimeout(3000);
        int status = c.getResponseCode();
        InputStream is = status >= 400 ? c.getErrorStream() : c.getInputStream();
        byte[] buf = is == null ? new byte[0] : is.readNBytes(2048);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("status", status);
        out.put("contentType", c.getContentType());
        out.put("body", new String(buf, StandardCharsets.UTF_8));
        return out;
    }
}
