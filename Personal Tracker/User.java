import java.io.Serializable;

public class User implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String userId;
    private String name;
    private String email;

    public User(String userId, String name, String email) {
        this.userId = requireText(userId, "User ID");
        updateProfile(name, email);
    }

    public String getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public void updateProfile(String name, String email) {
        this.name = requireText(name, "Name");
        this.email = email == null ? "" : email.trim();
    }

    private static String requireText(String value, String label) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(label + " cannot be empty.");
        }
        return value.trim();
    }
}
