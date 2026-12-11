package mg.eddy.demo.model;

public class Account {

    private final String id, email, role, profileId, displayName, specialty;

    public Account(
        String id,
        String email,
        String role,
        String profileId,
        String displayName,
        String specialty
    ) {
        this.id = id;
        this.email = email;
        this.role = role;
        this.profileId = profileId;
        this.displayName = displayName;
        this.specialty = specialty;
    }

    public String getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getRole() {
        return role;
    }

    public String getProfileId() {
        return profileId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getSpecialty() {
        return specialty;
    }

    public boolean isDoctor() {
        return "MEDECIN".equals(role);
    }
}
