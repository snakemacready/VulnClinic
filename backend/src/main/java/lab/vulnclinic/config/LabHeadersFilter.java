package lab.vulnclinic.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class LabHeadersFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        res.setHeader("X-Powered-By", "VulnClinic/1.0 (Spring Boot 3.3; Tomcat)");
        String origin = req.getHeader("Origin");
        if (origin != null && req.getRequestURI().startsWith("/api/")) {
            res.setHeader("Access-Control-Allow-Origin", origin);
            res.setHeader("Access-Control-Allow-Credentials", "true");
            res.setHeader("Access-Control-Allow-Methods", "GET,POST,PUT,PATCH,DELETE,OPTIONS");
            String requested = req.getHeader("Access-Control-Request-Headers");
            res.setHeader("Access-Control-Allow-Headers", requested != null ? requested : "Authorization,Content-Type");
            if ("OPTIONS".equalsIgnoreCase(req.getMethod())) {
                res.setStatus(200);
                return;
            }
        }
        chain.doFilter(req, res);
    }
}
