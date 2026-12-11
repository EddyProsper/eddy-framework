package mg.eddy.demo;

import static org.junit.jupiter.api.Assertions.*;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import java.awt.image.BufferedImage;
import java.util.UUID;
import mg.eddy.demo.model.Account;
import mg.eddy.demo.model.Patient;
import mg.eddy.demo.repository.PatientRepository;
import mg.eddy.demo.service.DossierQrServlet;
import mg.eddy.demo.service.PasswordService;
import mg.eddy.demo.service.TextEncoding;
import org.junit.jupiter.api.Test;

class PatientAppTest {

    @Test
    void dossierQrCodeDecodesToItsPatientLink() throws Exception {
        String link = "http://localhost:8080/eddy-demo/dossier?id=" + UUID.randomUUID();
        BufferedImage image = DossierQrServlet.imageForUrl(link);
        int[] pixels = image.getRGB(
            0,
            0,
            image.getWidth(),
            image.getHeight(),
            null,
            0,
            image.getWidth()
        );
        BinaryBitmap bitmap = new BinaryBitmap(
            new HybridBinarizer(new RGBLuminanceSource(image.getWidth(), image.getHeight(), pixels))
        );
        assertEquals(link, new QRCodeReader().decode(bitmap).getText());
    }

    @Test
    void freshDatabaseOpensWithDemoAccounts() {
        PatientRepository repo = new PatientRepository(
            "jdbc:h2:mem:fresh-" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1"
        );
        assertFalse(repo.hasAccounts());
        repo.ensureDemoAccounts();
        assertTrue(repo.hasAccounts());
        assertTrue(repo.demoAccountsReady());
        assertNotNull(
            repo.authenticate(
                PatientRepository.DEMO_DOCTOR_EMAIL,
                PatientRepository.DEMO_DOCTOR_PASSWORD
            )
        );
        assertNotNull(
            repo.authenticate(
                PatientRepository.DEMO_PATIENT_EMAIL,
                PatientRepository.DEMO_PATIENT_PASSWORD
            )
        );
    }

    @Test
    void repairsOldMojibakeWithoutChangingCorrectText() {
        assertEquals("Médecine générale", TextEncoding.repair("MÃ©decine gÃ©nÃ©rale"));
        assertEquals("Médecine générale", TextEncoding.repair("Médecine générale"));
        assertEquals("âme", TextEncoding.repair("âme"));
        String url = "jdbc:h2:mem:encoding-" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";
        PatientRepository original = new PatientRepository(url);
        original.bootstrapDoctor("encoding@example.test", "1", "Dr Test", "MÃ©decine gÃ©nÃ©rale");
        PatientRepository repaired = new PatientRepository(url);
        assertEquals(
            "Médecine générale",
            repaired.authenticate("encoding@example.test", "1").getSpecialty()
        );
    }

    @Test
    void demoAccountsAreAvailableWithoutChangingExistingAccount() {
        PatientRepository repo = new PatientRepository(
            "jdbc:h2:mem:demo-" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1"
        );
        repo.bootstrapDoctor("original@example.test", "secret", "Dr Original", "Généraliste");
        repo.ensureDemoAccounts();
        repo.ensureDemoAccounts();
        assertTrue(repo.demoAccountsReady());
        assertNotNull(repo.authenticate("original@example.test", "secret"));
        Account doctor = repo.authenticate(
            PatientRepository.DEMO_DOCTOR_EMAIL,
            PatientRepository.DEMO_DOCTOR_PASSWORD
        );
        Account patient = repo.authenticate(
            PatientRepository.DEMO_PATIENT_EMAIL,
            PatientRepository.DEMO_PATIENT_PASSWORD
        );
        assertTrue(doctor.isDoctor());
        assertFalse(patient.isDoctor());
        assertEquals(1, repo.listForDoctor(doctor.getProfileId()).size());
        assertNotNull(repo.findForAccount(patient));
    }

    @Test
    void passwordsAreSaltedAndVerified() {
        String first = PasswordService.hash("1");
        String second = PasswordService.hash("1");
        assertNotEquals(first, second);
        assertTrue(PasswordService.verify("1", first));
        assertFalse(PasswordService.verify("incorrect", first));
        assertThrows(IllegalArgumentException.class, () -> PasswordService.hash(""));
    }

    @Test
    void patientIdsAreUniqueAndScopedToDoctor() {
        String suffix = UUID.randomUUID().toString();
        PatientRepository repo = new PatientRepository(
            "jdbc:h2:mem:test-" + suffix + ";DB_CLOSE_DELAY=-1"
        );
        assertFalse(repo.hasAccounts());
        assertThrows(IllegalArgumentException.class, () ->
            repo.bootstrapDoctor(null, null, null, null)
        );
        String doctorEmail = "doctor-" + suffix + "@example.test";
        // The application bootstrap is idempotent on an empty database; this test uses a fresh H2 URL.
        repo.bootstrapDoctor(doctorEmail, "1", "Dr Test", "Généraliste");
        assertTrue(repo.hasAccounts());
        Account doctor = repo.authenticate(doctorEmail, "1");
        assertNotNull(doctor);
        Patient one = repo.create(
            doctor.getProfileId(),
            "Alice Test",
            "2000-01-02",
            "123",
            "alice-" + suffix + "@example.test",
            "2"
        );
        Patient two = repo.create(
            doctor.getProfileId(),
            "Bob Test",
            "2001-02-03",
            "456",
            "bob-" + suffix + "@example.test",
            "3"
        );
        assertNotEquals(one.getId(), two.getId());
        String qrToken = repo.qrTokenForPatient(one.getId());
        assertNotEquals(one.getId(), qrToken);
        assertEquals(one.getId(), repo.findByQrToken(qrToken).getId());
        assertNull(repo.findByQrToken(two.getId()));
        assertEquals(2, repo.listForDoctor(doctor.getProfileId()).size());
        assertNull(repo.findForDoctor(one.getId(), UUID.randomUUID().toString()));
        Account patient = repo.authenticate(one.getEmail(), "2");
        assertEquals("PATIENT", patient.getRole());
        assertEquals(one.getId(), repo.findForAccount(patient).getId());
    }
}
