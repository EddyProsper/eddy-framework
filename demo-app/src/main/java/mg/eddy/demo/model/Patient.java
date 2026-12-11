package mg.eddy.demo.model;

public class Patient {

    private final String id, name, birthDate, phone, email, doctorName;

    public Patient(
        String id,
        String name,
        String birthDate,
        String phone,
        String email,
        String doctorName
    ) {
        this.id = id;
        this.name = name;
        this.birthDate = birthDate;
        this.phone = phone;
        this.email = email;
        this.doctorName = doctorName;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getBirthDate() {
        return birthDate;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }

    public String getDoctorName() {
        return doctorName;
    }
}
