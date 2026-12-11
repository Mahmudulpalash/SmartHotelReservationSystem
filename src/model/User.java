package model;

// Abstraction & Encapsulation: Abstract parent class for Customer and Admin
public abstract class User {
    private String userId;
    private String name;
    private String email;
    private String phone;
    private String password;

    public User(String userId, String name, String email, String phone, String password) {
        this.userId = userId;
        setName(name);
        setEmail(email);
        this.phone = phone;
        setPassword(password);
    }

    // Abstract method: child classes MUST provide their own role
    public abstract String getRole();

    // Encapsulated getters & setters with simple validation
    public String getUserId() { return userId; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getPassword() { return password; }

    public void setName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Name cannot be empty.");
        }
        this.name = name.trim();
    }

    public void setEmail(String email) {
        if (email == null || !email.contains("@")) {
            throw new IllegalArgumentException("Please enter a valid email address.");
        }
        this.email = email.trim().toLowerCase();
    }

    public void setPassword(String password) {
        if (password == null || password.length() < 4) {
            throw new IllegalArgumentException("Password must be at least 4 characters.");
        }
        this.password = password;
    }
}
