package mg.eddy.demo.model;

import java.util.List;

public class Consultation {

    private final String id, patientId, patientName, doctorName, reason, symptoms, status, diagnosis, createdAt, answeredAt;
    private final List<Prescription> prescriptions;

    public Consultation(
        String id,
        String patientId,
        String patientName,
        String doctorName,
        String reason,
        String symptoms,
        String status,
        String diagnosis,
        String createdAt,
        String answeredAt,
        List<Prescription> prescriptions
    ) {
        this.id = id;
        this.patientId = patientId;
        this.patientName = patientName;
        this.doctorName = doctorName;
        this.reason = reason;
        this.symptoms = symptoms;
        this.status = status;
        this.diagnosis = diagnosis;
        this.createdAt = createdAt;
        this.answeredAt = answeredAt;
        this.prescriptions = prescriptions;
    }

    public String getId() {
        return id;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getPatientName() {
        return patientName;
    }

    public String getDoctorName() {
        return doctorName;
    }

    public String getReason() {
        return reason;
    }

    public String getSymptoms() {
        return symptoms;
    }

    public String getStatus() {
        return status;
    }

    public String getDiagnosis() {
        return diagnosis;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public String getAnsweredAt() {
        return answeredAt;
    }

    public List<Prescription> getPrescriptions() {
        return prescriptions;
    }

    public boolean isPending() {
        return "EN_ATTENTE".equals(status);
    }
}
