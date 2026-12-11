package model;

// Inheritance: Admin inherits from User and represents Hotel Admin / Receptionist
public class Admin extends User {

    public Admin(String userId, String name, String email, String phone, String password) {
        super(userId, name, email, phone, password);
    }

    @Override
    public String getRole() {
        return "ADMIN";
    }
}
