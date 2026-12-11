package mg.eddy.demo.controller;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import mg.eddy.annotation.MyController;
import mg.eddy.annotation.URLAnnotation;
import mg.eddy.demo.model.Account;
import mg.eddy.demo.model.Consultation;
import mg.eddy.demo.model.Medication;
import mg.eddy.demo.model.Patient;
import mg.eddy.demo.service.AppData;
import mg.eddy.mapping.HTTPMethod;
import mg.eddy.util.ModelView;
import mg.eddy.util.RedirectView;

@MyController
public class PatientAppController {

    private Account account(HttpServletRequest request) {
        return (Account) request.getSession().getAttribute("account");
    }

    private ModelView view(String name, HttpServletRequest request) {
        return new ModelView(name)
            .add("account", account(request))
            .add("demoAccountsReady", AppData.PATIENTS.demoAccountsReady());
    }

    @URLAnnotation(value = "/setup")
    public ModelView setupPage(HttpServletRequest request) {
        return view("setup.jsp", request);
    }

    @URLAnnotation(value = "/setup", httpMethod = HTTPMethod.POST)
    public Object setup(
        HttpServletRequest request,
        String name,
        String email,
        String password,
        String specialty
    ) {
        try {
            AppData.PATIENTS.bootstrapDoctor(email, password, name, specialty);
            AppData.PATIENTS.ensureDemoAccounts();
            return new RedirectView("/login");
        } catch (IllegalArgumentException e) {
            return view("setup.jsp", request).add("error", e.getMessage());
        }
    }

    @URLAnnotation(value = "/login")
    public ModelView loginPage(HttpServletRequest request) {
        if (account(request) != null) return dashboard(request);
        return view("login.jsp", request);
    }

    @URLAnnotation(value = "/login", httpMethod = HTTPMethod.POST)
    public Object login(HttpServletRequest request, String email, String password) {
        Account found = AppData.PATIENTS.authenticate(email, password);
        if (found == null) return view("login.jsp", request).add(
            "error",
            "Identifiants incorrects."
        );
        request.changeSessionId();
        request.getSession().setAttribute("account", found);
        String destination = (String) request.getSession().getAttribute("requestedDossier");
        request.getSession().removeAttribute("requestedDossier");
        return new RedirectView(destination == null ? "/" : destination);
    }

    @URLAnnotation(value = "/logout", httpMethod = HTTPMethod.POST)
    public RedirectView logout(HttpServletRequest request) {
        request.getSession().invalidate();
        return new RedirectView("/login");
    }

    @URLAnnotation(value = "/")
    public ModelView dashboard(HttpServletRequest request) {
        Account a = account(request);
        if (a.isDoctor()) return view("dashboard.jsp", request)
            .add("patients", AppData.PATIENTS.listForDoctor(a.getProfileId()))
            .add("consultations", AppData.CLINICAL.listForDoctor(a.getProfileId()));
        return patientView(request, AppData.PATIENTS.findForAccount(a));
    }

    @URLAnnotation(value = "/medecin")
    public ModelView doctor(HttpServletRequest request) {
        return view("doctor.jsp", request);
    }

    @URLAnnotation(value = "/patients")
    public ModelView patients(HttpServletRequest request) {
        return view("patients.jsp", request).add(
            "patients",
            AppData.PATIENTS.listForDoctor(account(request).getProfileId())
        );
    }

    @URLAnnotation(value = "/patients/new")
    public ModelView newPatient(HttpServletRequest request) {
        return view("patient-form.jsp", request);
    }

    @URLAnnotation(value = "/patients/new", httpMethod = HTTPMethod.POST)
    public Object createPatient(
        HttpServletRequest request,
        String name,
        String birthDate,
        String phone,
        String email,
        String password
    ) {
        try {
            Patient patient = AppData.PATIENTS.create(
                account(request).getProfileId(),
                name,
                birthDate,
                phone,
                email,
                password
            );
            return new RedirectView("/patients/view?id=" + patient.getId());
        } catch (IllegalArgumentException e) {
            return view("patient-form.jsp", request).add("error", e.getMessage());
        }
    }

    @URLAnnotation(value = "/patients/view")
    public ModelView patientDetail(HttpServletRequest request, String id) {
        Patient patient = AppData.PATIENTS.findForDoctor(id, account(request).getProfileId());
        return patientView(request, patient);
    }

    @URLAnnotation(value = "/dossier")
    public ModelView dossier(HttpServletRequest request, String id) {
        Account a = account(request);
        Patient patient = a.isDoctor()
            ? AppData.PATIENTS.findForDoctor(id, a.getProfileId())
            : AppData.PATIENTS.findForAccount(a);
        if (patient != null && !patient.getId().equals(id)) patient = null;
        return patientView(request, patient);
    }

    private ModelView patientView(HttpServletRequest request, Patient patient) {
        return view("patient.jsp", request)
            .add("patient", patient)
            .add(
                "qrToken",
                patient == null ? null : AppData.PATIENTS.qrTokenForPatient(patient.getId())
            )
            .add(
                "consultations",
                patient == null
                    ? java.util.Collections.emptyList()
                    : AppData.CLINICAL.listForPatient(patient.getId())
            );
    }

    @URLAnnotation(value = "/dossier/partage")
    public ModelView sharedDossier(String token) {
        Patient patient = AppData.PATIENTS.findByQrToken(token);
        return new ModelView("shared-dossier.jsp")
            .add("patient", patient)
            .add(
                "consultations",
                patient == null
                    ? java.util.Collections.emptyList()
                    : AppData.CLINICAL.listForPatient(patient.getId())
            );
    }

    @URLAnnotation(value = "/profil")
    public ModelView profile(HttpServletRequest request) {
        Account a = account(request);
        return a.isDoctor() ? doctor(request) : dashboard(request);
    }

    @URLAnnotation(value = "/consultations")
    public ModelView consultations(HttpServletRequest request) {
        Account a = account(request);
        return view("consultations.jsp", request).add(
            "consultations",
            a.isDoctor()
                ? AppData.CLINICAL.listForDoctor(a.getProfileId())
                : AppData.CLINICAL.listForPatient(a.getProfileId())
        );
    }

    @URLAnnotation(value = "/consultations/new")
    public ModelView newConsultation(HttpServletRequest request) {
        return view("consultation-form.jsp", request);
    }

    @URLAnnotation(value = "/consultations/new", httpMethod = HTTPMethod.POST)
    public Object createConsultation(HttpServletRequest request, String reason, String symptoms) {
        try {
            Consultation consultation = AppData.CLINICAL.requestConsultation(
                account(request).getProfileId(),
                reason,
                symptoms
            );
            return new RedirectView("/consultations/view?id=" + consultation.getId());
        } catch (IllegalArgumentException e) {
            return view("consultation-form.jsp", request).add("error", e.getMessage());
        }
    }

    @URLAnnotation(value = "/consultations/view")
    public ModelView consultationDetail(HttpServletRequest request, String id) {
        Account a = account(request);
        Consultation consultation = a.isDoctor()
            ? AppData.CLINICAL.findForDoctor(id, a.getProfileId())
            : AppData.CLINICAL.findForPatient(id, a.getProfileId());
        return view("consultation.jsp", request)
            .add("consultation", consultation)
            .add(
                "medications",
                a.isDoctor()
                    ? AppData.CLINICAL.medications(a.getProfileId(), true)
                    : java.util.Collections.emptyList()
            );
    }

    @URLAnnotation(value = "/consultations/answer", httpMethod = HTTPMethod.POST)
    public Object answerConsultation(HttpServletRequest request, String id, String diagnosis) {
        try {
            String[] ids = request.getParameterValues("medicationId");
            String[] doses = request.getParameterValues("dosage");
            AppData.CLINICAL.answer(
                id,
                account(request).getProfileId(),
                diagnosis,
                ids == null ? new String[0] : ids,
                doses == null ? new String[0] : doses
            );
            return new RedirectView("/consultations/view?id=" + id);
        } catch (IllegalArgumentException e) {
            return consultationDetail(request, id).add("error", e.getMessage());
        }
    }

    @URLAnnotation(value = "/medicaments")
    public ModelView medications(HttpServletRequest request) {
        return view("medications.jsp", request).add(
            "medications",
            AppData.CLINICAL.medications(account(request).getProfileId(), false)
        );
    }

    @URLAnnotation(value = "/medicaments/new")
    public ModelView newMedication(HttpServletRequest request) {
        return view("medication-form.jsp", request);
    }

    @URLAnnotation(value = "/medicaments/new", httpMethod = HTTPMethod.POST)
    public Object createMedication(
        HttpServletRequest request,
        String name,
        String form,
        String strength
    ) {
        try {
            AppData.CLINICAL.addMedication(account(request).getProfileId(), name, form, strength);
            return new RedirectView("/medicaments");
        } catch (IllegalArgumentException e) {
            return view("medication-form.jsp", request).add("error", e.getMessage());
        }
    }

    @URLAnnotation(value = "/medicaments/edit")
    public ModelView editMedication(HttpServletRequest request, String id) {
        return view("medication-form.jsp", request).add(
            "medication",
            AppData.CLINICAL.medication(id, account(request).getProfileId())
        );
    }

    @URLAnnotation(value = "/medicaments/edit", httpMethod = HTTPMethod.POST)
    public Object updateMedication(
        HttpServletRequest request,
        String id,
        String name,
        String form,
        String strength
    ) {
        try {
            if (
                !AppData.CLINICAL.updateMedication(
                    id,
                    account(request).getProfileId(),
                    name,
                    form,
                    strength,
                    "on".equals(request.getParameter("active"))
                )
            ) return editMedication(request, id);
            return new RedirectView("/medicaments");
        } catch (IllegalArgumentException e) {
            return editMedication(request, id).add("error", e.getMessage());
        }
    }
}
