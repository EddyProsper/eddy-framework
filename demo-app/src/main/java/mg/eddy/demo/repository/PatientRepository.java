package mg.eddy.demo.repository;

import java.sql.*;
import java.util.*;
import mg.eddy.demo.model.Account;
import mg.eddy.demo.model.Patient;
import mg.eddy.demo.service.PasswordService;
import mg.eddy.demo.service.TextEncoding;

public class PatientRepository {

    public static final String DEMO_DOCTOR_EMAIL = "demo.medecin@eddy.test";
    public static final String DEMO_PATIENT_EMAIL = "demo.patient@eddy.test";
    public static final String DEMO_DOCTOR_PASSWORD = "medecin123";
    public static final String DEMO_PATIENT_PASSWORD = "patient123";
    private volatile boolean demoAccountsReady;
    private final String url;

    public PatientRepository() {
        String configured = System.getenv("EDDY_DB_URL");
        url =
            configured == null || configured.trim().isEmpty()
                ? "jdbc:h2:~/eddy-patients"
                : configured;
        initialize();
    }

    public PatientRepository(String url) {
        this.url = url;
        initialize();
    }

    private Connection connect() throws SQLException {
        try {
            Class.forName("org.h2.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("Pilote H2 absent", e);
        }
        return DriverManager.getConnection(url, "sa", "");
    }

    private void initialize() {
        try (Connection c = connect(); Statement s = c.createStatement()) {
            s.execute(
                "CREATE TABLE IF NOT EXISTS account (id VARCHAR(36) PRIMARY KEY, email VARCHAR(254) NOT NULL UNIQUE, password_hash VARCHAR(255) NOT NULL, role VARCHAR(16) NOT NULL CHECK (role IN ('MEDECIN','PATIENT')))"
            );
            s.execute(
                "CREATE TABLE IF NOT EXISTS doctor (id VARCHAR(36) PRIMARY KEY, account_id VARCHAR(36) NOT NULL UNIQUE REFERENCES account(id), name VARCHAR(120) NOT NULL, specialty VARCHAR(120) NOT NULL)"
            );
            s.execute(
                "CREATE TABLE IF NOT EXISTS patient (id VARCHAR(36) PRIMARY KEY, account_id VARCHAR(36) NOT NULL UNIQUE REFERENCES account(id), doctor_id VARCHAR(36) NOT NULL REFERENCES doctor(id), name VARCHAR(120) NOT NULL, birth_date DATE NOT NULL, phone VARCHAR(40) NOT NULL, qr_token VARCHAR(36))"
            );
            s.execute("ALTER TABLE patient ADD COLUMN IF NOT EXISTS qr_token VARCHAR(36)");
            try (
                ResultSet patients = s.executeQuery(
                    "SELECT id FROM patient WHERE qr_token IS NULL"
                );
                PreparedStatement update = c.prepareStatement(
                    "UPDATE patient SET qr_token=? WHERE id=?"
                )
            ) {
                while (patients.next()) {
                    update.setString(1, UUID.randomUUID().toString());
                    update.setString(2, patients.getString(1));
                    update.executeUpdate();
                }
            }
            s.execute(
                "CREATE UNIQUE INDEX IF NOT EXISTS idx_patient_qr_token ON patient(qr_token)"
            );
            repairStoredText(c);
        } catch (SQLException e) {
            throw new IllegalStateException("Initialisation de la base impossible", e);
        }
    }

    private static void repairStoredText(Connection c) throws SQLException {
        try (
            PreparedStatement read = c.prepareStatement("SELECT id,name,specialty FROM doctor");
            PreparedStatement write = c.prepareStatement(
                "UPDATE doctor SET name=?,specialty=? WHERE id=?"
            );
            ResultSet rows = read.executeQuery()
        ) {
            while (rows.next()) {
                String name = rows.getString("name"),
                    specialty = rows.getString("specialty");
                String fixedName = TextEncoding.repair(name),
                    fixedSpecialty = TextEncoding.repair(specialty);
                if (!name.equals(fixedName) || !specialty.equals(fixedSpecialty)) {
                    write.setString(1, fixedName);
                    write.setString(2, fixedSpecialty);
                    write.setString(3, rows.getString("id"));
                    write.executeUpdate();
                }
            }
        }
        try (
            PreparedStatement read = c.prepareStatement("SELECT id,name,phone FROM patient");
            PreparedStatement write = c.prepareStatement(
                "UPDATE patient SET name=?,phone=? WHERE id=?"
            );
            ResultSet rows = read.executeQuery()
        ) {
            while (rows.next()) {
                String name = rows.getString("name"),
                    phone = rows.getString("phone");
                String fixedName = TextEncoding.repair(name),
                    fixedPhone = TextEncoding.repair(phone);
                if (!name.equals(fixedName) || !phone.equals(fixedPhone)) {
                    write.setString(1, fixedName);
                    write.setString(2, fixedPhone);
                    write.setString(3, rows.getString("id"));
                    write.executeUpdate();
                }
            }
        }
    }

    public boolean hasAccounts() {
        try (
            Connection c = connect();
            Statement s = c.createStatement();
            ResultSet r = s.executeQuery("SELECT COUNT(*) FROM account")
        ) {
            r.next();
            return r.getInt(1) != 0;
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public boolean demoAccountsReady() {
        return demoAccountsReady;
    }

    public synchronized void ensureDemoAccounts() {
        Account doctor = authenticate(DEMO_DOCTOR_EMAIL, DEMO_DOCTOR_PASSWORD);
        Account patient = authenticate(DEMO_PATIENT_EMAIL, DEMO_PATIENT_PASSWORD);
        if (doctor != null && doctor.isDoctor() && patient != null && !patient.isDoctor()) {
            demoAccountsReady = true;
            return;
        }
        try (Connection c = connect()) {
            try (
                PreparedStatement s = c.prepareStatement(
                    "SELECT COUNT(*) FROM account WHERE email IN (?,?)"
                )
            ) {
                s.setString(1, DEMO_DOCTOR_EMAIL);
                s.setString(2, DEMO_PATIENT_EMAIL);
                try (ResultSet r = s.executeQuery()) {
                    r.next();
                    if (r.getInt(1) != 0) return;
                }
            }
            String doctorAccountId = UUID.randomUUID().toString();
            String patientAccountId = UUID.randomUUID().toString();
            String doctorId = UUID.randomUUID().toString();
            String patientId = UUID.randomUUID().toString();
            c.setAutoCommit(false);
            try {
                try (
                    PreparedStatement s = c.prepareStatement(
                        "INSERT INTO account VALUES (?,?,?,'MEDECIN')"
                    )
                ) {
                    s.setString(1, doctorAccountId);
                    s.setString(2, DEMO_DOCTOR_EMAIL);
                    s.setString(3, PasswordService.hash(DEMO_DOCTOR_PASSWORD));
                    s.executeUpdate();
                }
                try (
                    PreparedStatement s = c.prepareStatement("INSERT INTO doctor VALUES (?,?,?,?)")
                ) {
                    s.setString(1, doctorId);
                    s.setString(2, doctorAccountId);
                    s.setString(3, "Dr Démo");
                    s.setString(4, "Médecine générale");
                    s.executeUpdate();
                }
                try (
                    PreparedStatement s = c.prepareStatement(
                        "INSERT INTO account VALUES (?,?,?,'PATIENT')"
                    )
                ) {
                    s.setString(1, patientAccountId);
                    s.setString(2, DEMO_PATIENT_EMAIL);
                    s.setString(3, PasswordService.hash(DEMO_PATIENT_PASSWORD));
                    s.executeUpdate();
                }
                try (
                    PreparedStatement s = c.prepareStatement(
                        "INSERT INTO patient(id,account_id,doctor_id,name,birth_date,phone,qr_token) VALUES (?,?,?,?,?,?,?)"
                    )
                ) {
                    s.setString(1, patientId);
                    s.setString(2, patientAccountId);
                    s.setString(3, doctorId);
                    s.setString(4, "Patient Démo");
                    s.setDate(5, java.sql.Date.valueOf("2000-01-01"));
                    s.setString(6, "0000000000");
                    s.setString(7, UUID.randomUUID().toString());
                    s.executeUpdate();
                }
                c.commit();
                demoAccountsReady = true;
            } catch (Exception e) {
                c.rollback();
                throw e;
            }
        } catch (Exception e) {
            throw new IllegalStateException("Création des comptes de démonstration impossible", e);
        }
    }

    public synchronized void bootstrapDoctor(
        String email,
        String password,
        String name,
        String specialty
    ) {
        if (hasAccounts()) return;
        if (blank(email) || blank(password) || blank(name)) throw new IllegalArgumentException(
            "Nom, e-mail et mot de passe requis."
        );
        if (
            !email.contains("@") ||
            email.length() > 254 ||
            name.length() > 120 ||
            (specialty != null && specialty.length() > 120)
        ) {
            throw new IllegalArgumentException("Informations du médecin invalides.");
        }
        String accountId = UUID.randomUUID().toString(),
            doctorId = UUID.randomUUID().toString();
        try (Connection c = connect()) {
            c.setAutoCommit(false);
            try (
                PreparedStatement a = c.prepareStatement(
                    "INSERT INTO account VALUES (?, ?, ?, 'MEDECIN')"
                );
                PreparedStatement d = c.prepareStatement("INSERT INTO doctor VALUES (?, ?, ?, ?)")
            ) {
                a.setString(1, accountId);
                a.setString(2, email.trim().toLowerCase(Locale.ROOT));
                a.setString(3, PasswordService.hash(password));
                a.executeUpdate();
                d.setString(1, doctorId);
                d.setString(2, accountId);
                d.setString(3, name.trim());
                d.setString(4, blank(specialty) ? "Médecine générale" : specialty.trim());
                d.executeUpdate();
                c.commit();
            } catch (Exception e) {
                c.rollback();
                throw e;
            }
        } catch (Exception e) {
            throw new IllegalStateException("Création du compte médecin impossible", e);
        }
    }

    public Account authenticate(String email, String password) {
        if (blank(email) || password == null) return null;
        String sql =
            "SELECT a.id, a.email, a.role, a.password_hash, COALESCE(d.id,p.id) profile_id, COALESCE(d.name,p.name) display_name, d.specialty FROM account a LEFT JOIN doctor d ON d.account_id=a.id LEFT JOIN patient p ON p.account_id=a.id WHERE a.email=?";
        try (Connection c = connect(); PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, email.trim().toLowerCase(Locale.ROOT));
            try (ResultSet r = s.executeQuery()) {
                if (
                    !r.next() || !PasswordService.verify(password, r.getString("password_hash"))
                ) return null;
                return new Account(
                    r.getString("id"),
                    r.getString("email"),
                    r.getString("role"),
                    r.getString("profile_id"),
                    r.getString("display_name"),
                    r.getString("specialty")
                );
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public List<Patient> listForDoctor(String doctorId) {
        List<Patient> patients = new ArrayList<>();
        try (
            Connection c = connect();
            PreparedStatement s = c.prepareStatement(
                patientSelect() + " WHERE p.doctor_id=? ORDER BY p.name"
            )
        ) {
            s.setString(1, doctorId);
            try (ResultSet r = s.executeQuery()) {
                while (r.next()) patients.add(readPatient(r));
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
        return patients;
    }

    public Patient findForAccount(Account account) {
        if (account.isDoctor()) return null;
        try (
            Connection c = connect();
            PreparedStatement s = c.prepareStatement(patientSelect() + " WHERE p.account_id=?")
        ) {
            s.setString(1, account.getId());
            try (ResultSet r = s.executeQuery()) {
                return r.next() ? readPatient(r) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public Patient findForDoctor(String patientId, String doctorId) {
        try (
            Connection c = connect();
            PreparedStatement s = c.prepareStatement(
                patientSelect() + " WHERE p.id=? AND p.doctor_id=?"
            )
        ) {
            s.setString(1, patientId);
            s.setString(2, doctorId);
            try (ResultSet r = s.executeQuery()) {
                return r.next() ? readPatient(r) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public String qrTokenForPatient(String patientId) {
        try (
            Connection c = connect();
            PreparedStatement s = c.prepareStatement("SELECT qr_token FROM patient WHERE id=?")
        ) {
            s.setString(1, patientId);
            try (ResultSet r = s.executeQuery()) {
                return r.next() ? r.getString(1) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public Patient findByQrToken(String token) {
        if (token == null || !token.matches("[0-9a-fA-F-]{36}")) return null;
        try (
            Connection c = connect();
            PreparedStatement s = c.prepareStatement(patientSelect() + " WHERE p.qr_token=?")
        ) {
            s.setString(1, token);
            try (ResultSet r = s.executeQuery()) {
                return r.next() ? readPatient(r) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public Patient create(
        String doctorId,
        String name,
        String birthDate,
        String phone,
        String email,
        String password
    ) {
        if (blank(name) || blank(phone) || blank(email)) throw new IllegalArgumentException(
            "Tous les champs sont requis."
        );
        java.sql.Date parsed;
        try {
            parsed = java.sql.Date.valueOf(birthDate);
            if (parsed.after(new java.util.Date())) throw new IllegalArgumentException(
                "Date de naissance future."
            );
        } catch (Exception e) {
            throw new IllegalArgumentException("Date de naissance invalide.");
        }
        String accountId = UUID.randomUUID().toString(),
            patientId = UUID.randomUUID().toString();
        try (Connection c = connect()) {
            c.setAutoCommit(false);
            try (
                PreparedStatement a = c.prepareStatement(
                    "INSERT INTO account VALUES (?, ?, ?, 'PATIENT')"
                );
                PreparedStatement p = c.prepareStatement(
                    "INSERT INTO patient(id,account_id,doctor_id,name,birth_date,phone,qr_token) VALUES (?, ?, ?, ?, ?, ?, ?)"
                )
            ) {
                a.setString(1, accountId);
                a.setString(2, email.trim().toLowerCase(Locale.ROOT));
                a.setString(3, PasswordService.hash(password));
                a.executeUpdate();
                p.setString(1, patientId);
                p.setString(2, accountId);
                p.setString(3, doctorId);
                p.setString(4, name.trim());
                p.setDate(5, parsed);
                p.setString(6, phone.trim());
                p.setString(7, UUID.randomUUID().toString());
                p.executeUpdate();
                c.commit();
            } catch (Exception e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) throw new IllegalArgumentException(
                "Cette adresse e-mail existe déjà."
            );
            throw new IllegalStateException(e);
        } catch (Exception e) {
            if (e instanceof RuntimeException) throw (RuntimeException) e;
            throw new IllegalStateException(e);
        }
        return findForDoctor(patientId, doctorId);
    }

    private static String patientSelect() {
        return "SELECT p.id,p.name,p.birth_date,p.phone,a.email,d.name doctor_name FROM patient p JOIN account a ON a.id=p.account_id JOIN doctor d ON d.id=p.doctor_id";
    }

    private static Patient readPatient(ResultSet r) throws SQLException {
        return new Patient(
            r.getString("id"),
            r.getString("name"),
            r.getDate("birth_date").toString(),
            r.getString("phone"),
            r.getString("email"),
            r.getString("doctor_name")
        );
    }

    private static boolean blank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
