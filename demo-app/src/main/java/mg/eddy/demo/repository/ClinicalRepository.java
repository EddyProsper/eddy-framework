package mg.eddy.demo.repository;

import java.sql.*;
import java.util.*;
import mg.eddy.demo.model.*;

public class ClinicalRepository {

    private final String url;

    public ClinicalRepository() {
        String configured = System.getenv("EDDY_DB_URL");
        url =
            configured == null || configured.trim().isEmpty()
                ? "jdbc:h2:~/eddy-patients"
                : configured;
        initialize();
    }

    public ClinicalRepository(String url) {
        this.url = url;
        initialize();
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url, "sa", "");
    }

    private void initialize() {
        try (Connection c = connect(); Statement s = c.createStatement()) {
            s.execute(
                "CREATE TABLE IF NOT EXISTS medication (id VARCHAR(36) PRIMARY KEY, doctor_id VARCHAR(36) NOT NULL REFERENCES doctor(id), name VARCHAR(120) NOT NULL, form VARCHAR(80) NOT NULL, strength VARCHAR(80) NOT NULL, active BOOLEAN NOT NULL DEFAULT TRUE)"
            );
            s.execute(
                "CREATE TABLE IF NOT EXISTS consultation (id VARCHAR(36) PRIMARY KEY, patient_id VARCHAR(36) NOT NULL REFERENCES patient(id), doctor_id VARCHAR(36) NOT NULL REFERENCES doctor(id), reason VARCHAR(160) NOT NULL, symptoms VARCHAR(2000) NOT NULL, status VARCHAR(16) NOT NULL CHECK (status IN ('EN_ATTENTE','TERMINEE')), diagnosis VARCHAR(2000), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, answered_at TIMESTAMP)"
            );
            s.execute(
                "CREATE TABLE IF NOT EXISTS prescription (id VARCHAR(36) PRIMARY KEY, consultation_id VARCHAR(36) NOT NULL REFERENCES consultation(id), medication_id VARCHAR(36) NOT NULL REFERENCES medication(id), medication_name VARCHAR(300) NOT NULL, dosage VARCHAR(500) NOT NULL)"
            );
        } catch (SQLException e) {
            throw new IllegalStateException("Initialisation clinique impossible", e);
        }
    }

    private static boolean blank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static String required(String value, int max, String label) {
        if (blank(value) || value.trim().length() > max) throw new IllegalArgumentException(
            label + " requis ou trop long."
        );
        return value.trim();
    }

    public Medication addMedication(String doctorId, String name, String form, String strength) {
        name = required(name, 120, "Nom du médicament");
        form = required(form, 80, "Forme");
        strength = required(strength, 80, "Dosage");
        String id = UUID.randomUUID().toString();
        try (
            Connection c = connect();
            PreparedStatement s = c.prepareStatement(
                "INSERT INTO medication(id,doctor_id,name,form,strength,active) VALUES(?,?,?,?,?,TRUE)"
            )
        ) {
            s.setString(1, id);
            s.setString(2, doctorId);
            s.setString(3, name);
            s.setString(4, form);
            s.setString(5, strength);
            s.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
        return new Medication(id, name, form, strength, true);
    }

    public List<Medication> medications(String doctorId, boolean activeOnly) {
        List<Medication> result = new ArrayList<>();
        String sql =
            "SELECT id,name,form,strength,active FROM medication WHERE doctor_id=?" +
            (activeOnly ? " AND active=TRUE" : "") +
            " ORDER BY name";
        try (Connection c = connect(); PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, doctorId);
            try (ResultSet r = s.executeQuery()) {
                while (r.next()) result.add(readMedication(r));
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
        return result;
    }

    public Medication medication(String id, String doctorId) {
        try (
            Connection c = connect();
            PreparedStatement s = c.prepareStatement(
                "SELECT id,name,form,strength,active FROM medication WHERE id=? AND doctor_id=?"
            )
        ) {
            s.setString(1, id);
            s.setString(2, doctorId);
            try (ResultSet r = s.executeQuery()) {
                return r.next() ? readMedication(r) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public boolean updateMedication(
        String id,
        String doctorId,
        String name,
        String form,
        String strength,
        boolean active
    ) {
        name = required(name, 120, "Nom du médicament");
        form = required(form, 80, "Forme");
        strength = required(strength, 80, "Dosage");
        try (
            Connection c = connect();
            PreparedStatement s = c.prepareStatement(
                "UPDATE medication SET name=?,form=?,strength=?,active=? WHERE id=? AND doctor_id=?"
            )
        ) {
            s.setString(1, name);
            s.setString(2, form);
            s.setString(3, strength);
            s.setBoolean(4, active);
            s.setString(5, id);
            s.setString(6, doctorId);
            return s.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Medication readMedication(ResultSet r) throws SQLException {
        return new Medication(
            r.getString("id"),
            r.getString("name"),
            r.getString("form"),
            r.getString("strength"),
            r.getBoolean("active")
        );
    }

    public Consultation requestConsultation(String patientId, String reason, String symptoms) {
        reason = required(reason, 160, "Motif");
        symptoms = required(symptoms, 2000, "Symptômes");
        String id = UUID.randomUUID().toString();
        try (
            Connection c = connect();
            PreparedStatement s = c.prepareStatement(
                "INSERT INTO consultation(id,patient_id,doctor_id,reason,symptoms,status) SELECT ?,p.id,p.doctor_id,?,?,'EN_ATTENTE' FROM patient p WHERE p.id=?"
            )
        ) {
            s.setString(1, id);
            s.setString(2, reason);
            s.setString(3, symptoms);
            s.setString(4, patientId);
            if (s.executeUpdate() != 1) throw new IllegalArgumentException(
                "Profil patient introuvable."
            );
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
        return findForPatient(id, patientId);
    }

    public List<Consultation> listForDoctor(String doctorId) {
        return list("c.doctor_id=?", doctorId);
    }

    public List<Consultation> listForPatient(String patientId) {
        return list("c.patient_id=?", patientId);
    }

    private List<Consultation> list(String where, String id) {
        List<Consultation> result = new ArrayList<>();
        try (
            Connection c = connect();
            PreparedStatement s = c.prepareStatement(
                select() + " WHERE " + where + " ORDER BY c.created_at DESC"
            )
        ) {
            s.setString(1, id);
            try (ResultSet r = s.executeQuery()) {
                while (r.next()) result.add(readConsultation(c, r));
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
        return result;
    }

    public Consultation findForDoctor(String id, String doctorId) {
        return find(id, "c.doctor_id", doctorId);
    }

    public Consultation findForPatient(String id, String patientId) {
        return find(id, "c.patient_id", patientId);
    }

    private Consultation find(String id, String ownerColumn, String ownerId) {
        try (
            Connection c = connect();
            PreparedStatement s = c.prepareStatement(
                select() + " WHERE c.id=? AND " + ownerColumn + "=?"
            )
        ) {
            s.setString(1, id);
            s.setString(2, ownerId);
            try (ResultSet r = s.executeQuery()) {
                return r.next() ? readConsultation(c, r) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String select() {
        return "SELECT c.*,p.name patient_name,d.name doctor_name FROM consultation c JOIN patient p ON p.id=c.patient_id JOIN doctor d ON d.id=c.doctor_id";
    }

    private static Consultation readConsultation(Connection c, ResultSet r) throws SQLException {
        List<Prescription> lines = new ArrayList<>();
        try (
            PreparedStatement s = c.prepareStatement(
                "SELECT medication_name,dosage FROM prescription WHERE consultation_id=? ORDER BY medication_name"
            )
        ) {
            s.setString(1, r.getString("id"));
            try (ResultSet p = s.executeQuery()) {
                while (p.next()) lines.add(new Prescription(p.getString(1), p.getString(2)));
            }
        }
        Timestamp answered = r.getTimestamp("answered_at");
        return new Consultation(
            r.getString("id"),
            r.getString("patient_id"),
            r.getString("patient_name"),
            r.getString("doctor_name"),
            r.getString("reason"),
            r.getString("symptoms"),
            r.getString("status"),
            r.getString("diagnosis"),
            r.getTimestamp("created_at").toLocalDateTime().toString().replace('T', ' '),
            answered == null ? null : answered.toLocalDateTime().toString().replace('T', ' '),
            lines
        );
    }

    public void answer(
        String consultationId,
        String doctorId,
        String diagnosis,
        String[] medicationIds,
        String[] dosages
    ) {
        diagnosis = required(diagnosis, 2000, "Réponse médicale");
        if (
            medicationIds.length != dosages.length || medicationIds.length > 3
        ) throw new IllegalArgumentException("Ordonnance invalide.");
        Set<String> unique = new HashSet<>();
        try (Connection c = connect()) {
            c.setAutoCommit(false);
            try {
                try (
                    PreparedStatement s = c.prepareStatement(
                        "UPDATE consultation SET diagnosis=?,status='TERMINEE',answered_at=CURRENT_TIMESTAMP WHERE id=? AND doctor_id=? AND status='EN_ATTENTE'"
                    )
                ) {
                    s.setString(1, diagnosis);
                    s.setString(2, consultationId);
                    s.setString(3, doctorId);
                    if (s.executeUpdate() != 1) throw new IllegalArgumentException(
                        "Consultation introuvable ou déjà traitée."
                    );
                }
                for (int i = 0; i < medicationIds.length; i++) {
                    String medId = medicationIds[i],
                        dose = dosages[i];
                    if (blank(medId) && blank(dose)) continue;
                    if (blank(medId) || !unique.add(medId)) throw new IllegalArgumentException(
                        "Choisissez des médicaments distincts."
                    );
                    dose = required(dose, 500, "Posologie");
                    try (
                        PreparedStatement m = c.prepareStatement(
                            "SELECT name,form,strength FROM medication WHERE id=? AND doctor_id=? AND active=TRUE"
                        )
                    ) {
                        m.setString(1, medId);
                        m.setString(2, doctorId);
                        try (ResultSet r = m.executeQuery()) {
                            if (!r.next()) throw new IllegalArgumentException(
                                "Médicament indisponible."
                            );
                            String snapshot =
                                r.getString(1) + " · " + r.getString(2) + " · " + r.getString(3);
                            try (
                                PreparedStatement p = c.prepareStatement(
                                    "INSERT INTO prescription VALUES(?,?,?,?,?)"
                                )
                            ) {
                                p.setString(1, UUID.randomUUID().toString());
                                p.setString(2, consultationId);
                                p.setString(3, medId);
                                p.setString(4, snapshot);
                                p.setString(5, dose);
                                p.executeUpdate();
                            }
                        }
                    }
                }
                c.commit();
            } catch (Exception e) {
                c.rollback();
                if (e instanceof RuntimeException) throw (RuntimeException) e;
                throw e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }
}
