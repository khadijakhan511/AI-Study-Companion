package model;

/** Parent class holding basic identity details. */
public class User {
    private final String userId;
    private String name;
    private String email;

    public User(String userId, String name, String email) {
        if (userId == null || userId.trim().isEmpty()) {
            throw new IllegalArgumentException("User id cannot be blank.");
        }
        this.userId = userId.trim();
        setName(name);
        setEmail(email);
    }

    public String getUserId() { return userId; }

    public String getName() { return name; }

    public String getEmail() { return email; }

    public void setName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Name cannot be blank.");
        }
        this.name = name.trim();
    }

    public void setEmail(String email) {
        String value = email == null ? "" : email.trim();
        if (!value.isEmpty() && !value.contains("@")) {
            throw new IllegalArgumentException("Email must contain '@'.");
        }
        this.email = value;
    }

    public String getDisplayName() { return name; }
}
