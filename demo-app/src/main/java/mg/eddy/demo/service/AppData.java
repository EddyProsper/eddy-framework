package mg.eddy.demo.service;

import mg.eddy.demo.repository.ClinicalRepository;
import mg.eddy.demo.repository.PatientRepository;

public final class AppData {

    public static final PatientRepository PATIENTS = new PatientRepository();
    public static final ClinicalRepository CLINICAL = new ClinicalRepository();

    private AppData() {}
}
