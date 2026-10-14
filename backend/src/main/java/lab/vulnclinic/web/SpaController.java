package lab.vulnclinic.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Serves the React single-page app for client-side routes. */
@Controller
public class SpaController {
    @GetMapping({"/login", "/forgot", "/patients", "/patients/{id}", "/appointments", "/messages",
            "/billing", "/documents", "/admin", "/profile"})
    public String spa() {
        return "forward:/index.html";
    }
}
