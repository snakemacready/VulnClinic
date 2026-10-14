package lab.vulnclinic.web;

import jakarta.servlet.http.HttpServletRequest;
import lab.vulnclinic.model.DiscountCode;
import lab.vulnclinic.model.Invoice;
import lab.vulnclinic.model.RefundRequest;
import lab.vulnclinic.repo.DiscountRepo;
import lab.vulnclinic.repo.InvoiceRepo;
import lab.vulnclinic.repo.RefundRepo;
import lab.vulnclinic.security.AuthContext;
import lab.vulnclinic.security.AuthUser;
import lab.vulnclinic.support.AuditLog;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
public class BillingController {
    private final InvoiceRepo invoices;
    private final RefundRepo refunds;
    private final DiscountRepo discounts;
    private final AuthContext auth;
    private final AuditLog audit;

    public BillingController(InvoiceRepo invoices, RefundRepo refunds, DiscountRepo discounts, AuthContext auth, AuditLog audit) {
        this.invoices = invoices;
        this.refunds = refunds;
        this.discounts = discounts;
        this.auth = auth;
        this.audit = audit;
    }

    public record PayReq(Long amountCents, List<String> discountCodes) {
    }

    public record RefundReq(Long amountCents, String reason) {
    }

    private Invoice invoice(Long id) {
        return invoices.findById(id).orElseThrow(() -> new ApiException(404, "Not found"));
    }

    @GetMapping("/api/invoices")
    public List<Invoice> list(HttpServletRequest r, @RequestParam(required = false) Long patientId) {
        AuthUser u = auth.current(r);
        if (auth.isPatient(u)) return invoices.findByPatientId(u.patientId());
        auth.requireStaff(u);
        return patientId != null ? invoices.findByPatientId(patientId) : invoices.findAll();
    }

    @GetMapping("/api/invoices/{id}")
    public Invoice get(HttpServletRequest r, @PathVariable Long id) {
        auth.current(r);
        return invoice(id);
    }

    @GetMapping("/api/discounts/validate")
    public Map<String, Object> validate(HttpServletRequest r, @RequestParam String code) {
        auth.current(r);
        DiscountCode d = discounts.findByCode(code).orElseThrow(() -> new ApiException(404, "Invalid code"));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("code", d.code);
        out.put("percentOff", d.percentOff);
        return out;
    }

    @PostMapping("/api/invoices/{id}/pay")
    public Map<String, Object> pay(HttpServletRequest r, @PathVariable Long id, @RequestBody PayReq req) {
        AuthUser u = auth.current(r);
        Invoice inv = invoice(id);
        auth.checkPatientAccess(u, inv.patientId);
        if ("PAID".equals(inv.status)) throw new ApiException(409, "Invoice already paid");
        long due = inv.amountCents;
        if (req.discountCodes() != null) {
            for (String code : req.discountCodes()) {
                DiscountCode d = discounts.findByCode(code).orElseThrow(() -> new ApiException(400, "Invalid code " + code));
                due = due * (100 - d.percentOff) / 100;
            }
        }
        long paid = req.amountCents() != null ? req.amountCents() : due;
        inv.paidCents = paid;
        inv.status = "PAID";
        invoices.save(inv);
        audit.add(u.username() + " paid invoice " + id + " amount " + paid + " (due " + due + ")");
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("invoiceId", inv.id);
        out.put("due", due);
        out.put("paid", paid);
        out.put("status", inv.status);
        return out;
    }

    @PostMapping("/api/invoices/{id}/refund-request")
    public RefundRequest requestRefund(HttpServletRequest r, @PathVariable Long id, @RequestBody RefundReq req) {
        AuthUser u = auth.current(r);
        Invoice inv = invoice(id);
        if (auth.isPatient(u)) auth.checkPatientAccess(u, inv.patientId);
        else auth.require(r, "BILLING", "ADMIN");
        RefundRequest rr = new RefundRequest();
        rr.invoiceId = id;
        rr.amountCents = req.amountCents() == null ? 0 : req.amountCents();
        rr.reason = req.reason();
        rr.requestedBy = u.id();
        rr.status = "PENDING";
        return refunds.save(rr);
    }

    @GetMapping("/api/refunds")
    public List<RefundRequest> refunds(HttpServletRequest r) {
        auth.require(r, "BILLING", "ADMIN");
        return refunds.findAll();
    }

    @PostMapping("/api/refunds/{id}/approve")
    public RefundRequest approve(HttpServletRequest r, @PathVariable Long id) {
        AuthUser u = auth.require(r, "BILLING", "ADMIN");
        RefundRequest rr = refunds.findById(id).orElseThrow(() -> new ApiException(404, "Not found"));
        rr.status = "APPROVED";
        rr.approvedBy = u.id();
        Invoice inv = invoice(rr.invoiceId);
        inv.paidCents = inv.paidCents - rr.amountCents;
        invoices.save(inv);
        audit.add(u.username() + " approved refund " + id + " amount " + rr.amountCents);
        return refunds.save(rr);
    }
}
