package lab.vulnclinic.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class PublicController {

    @GetMapping(value = "/public/find-clinic", produces = MediaType.TEXT_HTML_VALUE)
    public String findClinic(@RequestParam(defaultValue = "") String zip) {
        return "<html><head><title>Find a Clinic</title></head><body><h1>Find a Clinic</h1>"
                + "<form method=\"get\"><input name=\"zip\" placeholder=\"ZIP code\"><button>Search</button></form>"
                + "<p>No clinics found near ZIP: " + zip + "</p></body></html>";
    }

    @GetMapping("/internal/metadata")
    public Map<String, Object> internalMetadata(HttpServletRequest r) {
        String ip = r.getRemoteAddr();
        if (!"127.0.0.1".equals(ip) && !"0:0:0:0:0:0:0:1".equals(ip) && !"::1".equals(ip)) {
            throw new ApiException(403, "internal only");
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("instance", "vulnclinic-lab");
        out.put("internalToken", "FAKE-LAB-INTERNAL-TOKEN-0001");
        out.put("note", "Internal service response (synthetic).");
        return out;
    }
}
