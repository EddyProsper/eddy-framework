package mg.eddy.demo.model;

public class Medication {

    private final String id, name, form, strength;
    private final boolean active;

    public Medication(String id, String name, String form, String strength, boolean active) {
        this.id = id;
        this.name = name;
        this.form = form;
        this.strength = strength;
        this.active = active;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getForm() {
        return form;
    }

    public String getStrength() {
        return strength;
    }

    public boolean isActive() {
        return active;
    }
}
