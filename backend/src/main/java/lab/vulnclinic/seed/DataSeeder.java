package lab.vulnclinic.seed;

import lab.vulnclinic.model.AppUser;
import lab.vulnclinic.model.Appointment;
import lab.vulnclinic.model.DiscountCode;
import lab.vulnclinic.model.DocumentRecord;
import lab.vulnclinic.model.Invoice;
import lab.vulnclinic.model.LabResult;
import lab.vulnclinic.model.Message;
import lab.vulnclinic.model.Patient;
import lab.vulnclinic.model.Prescription;
import lab.vulnclinic.repo.AppUserRepo;
import lab.vulnclinic.repo.AppointmentRepo;
import lab.vulnclinic.repo.DiscountRepo;
import lab.vulnclinic.repo.DocumentRepo;
import lab.vulnclinic.repo.InvoiceRepo;
import lab.vulnclinic.repo.LabResultRepo;
import lab.vulnclinic.repo.MessageRepo;
import lab.vulnclinic.repo.PatientRepo;
import lab.vulnclinic.repo.PrescriptionRepo;
import lab.vulnclinic.security.Hash;
import lab.vulnclinic.support.AuditLog;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Seeds SYNTHETIC data only. Names are invented and any resemblance to real people is coincidental.
 * SSNs use the invalid 9xx area range, phones use 555-01xx, emails use the reserved .test TLD.
 */
@Component
public class DataSeeder implements ApplicationRunner {
    public static final String TEST_PASSWORD = "Clinic#Lab2026";
    public static final String DOCTOR_TOTP_SECRET = "JBSWY3DPEHPK3PXP";
    public static final String ADMIN_TOTP_SECRET = "GEZDGNBVGY3TQOJQ";

    private final AppUserRepo users;
    private final PatientRepo patients;
    private final AppointmentRepo appointments;
    private final PrescriptionRepo prescriptions;
    private final LabResultRepo labs;
    private final InvoiceRepo invoices;
    private final DiscountRepo discounts;
    private final MessageRepo messages;
    private final DocumentRepo documents;
    private final AuditLog audit;

    public DataSeeder(AppUserRepo users, PatientRepo patients, AppointmentRepo appointments,
                      PrescriptionRepo prescriptions, LabResultRepo labs, InvoiceRepo invoices,
                      DiscountRepo discounts, MessageRepo messages, DocumentRepo documents, AuditLog audit) {
        this.users = users;
        this.patients = patients;
        this.appointments = appointments;
        this.prescriptions = prescriptions;
        this.labs = labs;
        this.invoices = invoices;
        this.discounts = discounts;
        this.messages = messages;
        this.documents = documents;
        this.audit = audit;
    }

    private AppUser user(String username, String role, String fullName, String dept, String password,
                         boolean mfa, String totp, Long patientId) {
        AppUser u = new AppUser();
        u.username = username;
        u.role = role;
        u.fullName = fullName;
        u.department = dept;
        u.email = username.replace('.', '-') + "@example.test";
        u.passwordHash = Hash.sha256(password);
        u.mfaEnabled = mfa;
        u.totpSecret = totp;
        u.patientId = patientId;
        return users.save(u);
    }

    @Override
    public void run(ApplicationArguments args) {
        AppUser david = user("dr.david", "DOCTOR", "Dr. David Okonkwo", "Cardiology", TEST_PASSWORD, true, DOCTOR_TOTP_SECRET, null);
        AppUser dana = user("dr.dana", "DOCTOR", "Dr. Dana Whitlock", "Oncology", TEST_PASSWORD, false, null, null);
        AppUser nina = user("nina.nurse", "NURSE", "Nina Alvarado", "Cardiology", TEST_PASSWORD, false, null, null);
        user("nate.nurse", "NURSE", "Nate Svensson", "Oncology", TEST_PASSWORD, false, null, null);
        user("billing.bill", "BILLING", "Bill Ferreira", "Billing", TEST_PASSWORD, false, null, null);
        user("admin", "ADMIN", "Avery Admin", "IT", TEST_PASSWORD, true, ADMIN_TOTP_SECRET, null);
        user("svc-hl7", "SERVICE", "HL7 Interface Service", "Integration", "service", false, null, null);

        String[] first = {"Alice", "Bob", "Carmen", "Daniel", "Elena", "Farid", "Grace", "Hiro", "Imani", "Jonas", "Karina", "Liam"};
        String[] last = {"Hartwell", "Castellano", "Oduya", "Rask", "Voss", "Naidoo", "Lindqvist", "Tanabe", "Okafor", "Brandt", "Pellegrino", "Achterberg"};
        String[] dept = {"Cardiology", "Oncology", "Neurology"};
        String[] dx = {"Hypertension, stage 1", "Type 2 diabetes mellitus", "Migraine with aura", "Hypothyroidism",
                "Asthma, mild persistent", "Hyperlipidemia"};
        String[] allergies = {"Penicillin", "None known", "Sulfa drugs", "Latex"};
        String[] drugs = {"Lisinopril 10 mg", "Metformin 500 mg", "Sumatriptan 50 mg", "Levothyroxine 75 mcg",
                "Albuterol inhaler", "Atorvastatin 20 mg"};
        String[][] labDefs = {{"HbA1c", "6.1", "%"}, {"LDL cholesterol", "142", "mg/dL"}, {"TSH", "4.8", "mIU/L"}};

        for (int i = 1; i <= 12; i++) {
            Patient p = new Patient();
            p.mrn = String.format("MRN%06d", 100000 + i);
            p.firstName = first[i - 1];
            p.lastName = last[i - 1];
            p.dob = String.format("%04d-%02d-%02d", 1950 + (i * 7) % 50, 1 + (i * 5) % 12, 1 + (i * 11) % 28);
            p.ssn = String.format("900-%02d-%04d", 10 + i, 1000 + i * 37);
            p.phone = String.format("555-01%02d", i);
            p.email = (first[i - 1] + "." + last[i - 1]).toLowerCase() + "@example.test";
            p.address = i + "00 Fictional Way, Testville, ZZ 00000";
            p.insuranceId = String.format("INS-TEST-%05d", 20000 + i);
            p.department = dept[i % 3];
            p.primaryDoctorId = (i % 2 == 1) ? david.id : dana.id;
            p.allergies = allergies[i % allergies.length];
            p.notes = "Diagnosis: " + dx[i % dx.length] + ". Synthetic clinical note for lab use only.";
            p = patients.save(p);
            long pid = p.id;

            for (int a = 0; a < 2; a++) {
                Appointment ap = new Appointment();
                ap.patientId = pid;
                ap.doctorId = p.primaryDoctorId;
                ap.startTime = String.format("2026-11-%02dT%02d:30", 2 + i + a * 7, 9 + a);
                ap.reason = a == 0 ? "Follow-up visit" : "Medication review";
                ap.status = "BOOKED";
                appointments.save(ap);
            }

            Prescription rx = new Prescription();
            rx.patientId = pid;
            rx.doctorId = p.primaryDoctorId;
            rx.drug = drugs[i % drugs.length];
            rx.dosage = "1 daily";
            rx.status = "ACTIVE";
            rx.refillsRemaining = 2 + (i % 3);
            prescriptions.save(rx);
            if (i % 2 == 1) {
                Prescription rx2 = new Prescription();
                rx2.patientId = pid;
                rx2.doctorId = p.primaryDoctorId;
                rx2.drug = drugs[(i + 2) % drugs.length];
                rx2.dosage = "2 daily";
                rx2.status = "REQUESTED";
                rx2.refillsRemaining = 1;
                prescriptions.save(rx2);
            }

            for (int l = 0; l < 2; l++) {
                String[] d = labDefs[(i + l) % labDefs.length];
                LabResult lr = new LabResult();
                lr.patientId = pid;
                lr.testName = d[0];
                lr.resultValue = d[1];
                lr.units = d[2];
                lr.status = l == 0 ? "RELEASED" : "PENDING_REVIEW";
                lr.reviewedBy = l == 0 ? p.primaryDoctorId : null;
                labs.save(lr);
            }

            Invoice inv = new Invoice();
            inv.patientId = pid;
            inv.description = "Office visit";
            inv.amountCents = 12500 + i * 500L;
            inv.status = "UNPAID";
            invoices.save(inv);
            if (i % 2 == 0) {
                Invoice paid = new Invoice();
                paid.patientId = pid;
                paid.description = "Lab panel";
                paid.amountCents = 8000;
                paid.paidCents = 8000;
                paid.status = "PAID";
                invoices.save(paid);
            }

            Message m = new Message();
            m.patientId = pid;
            m.senderId = nina.id;
            m.subject = "Appointment reminder";
            m.body = "Please arrive 15 minutes early for your next visit.";
            m.createdAt = "2026-10-01T08:00:00Z";
            messages.save(m);
        }

        // Patient accounts map to patient ids 1, 2, 3 (insertion order above)
        user("alice.patient", "PATIENT", "Alice Hartwell", "", TEST_PASSWORD, false, null, 1L);
        user("bob.patient", "PATIENT", "Bob Castellano", "", TEST_PASSWORD, false, null, 2L);
        user("carmen.patient", "PATIENT", "Carmen Oduya", "", TEST_PASSWORD, false, null, 3L);

        for (String[] dc : new String[][]{{"WELCOME10", "10"}, {"LOYAL20", "20"}, {"STAFF50", "50"}}) {
            DiscountCode c = new DiscountCode();
            c.code = dc[0];
            c.percentOff = Integer.parseInt(dc[1]);
            discounts.save(c);
        }

        for (long pid = 1; pid <= 3; pid++) {
            DocumentRecord d = new DocumentRecord();
            d.patientId = pid;
            d.filename = "consent-form-template.txt";
            d.title = "Consent form";
            d.uploadedBy = nina.id;
            documents.save(d);
        }

        audit.add("seed complete: 12 patients, 10 users");
    }
}
