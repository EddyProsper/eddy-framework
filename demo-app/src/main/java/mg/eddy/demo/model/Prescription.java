package mg.eddy.demo.model;

public class Prescription {

    private final String medicationName, dosage;

    public Prescription(String medicationName, String dosage) {
        this.medicationName = medicationName;
        this.dosage = dosage;
    }

    public String getMedicationName() {
        return medicationName;
    }

    public String getDosage() {
        return dosage;
    }
}
