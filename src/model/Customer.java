package model;

// Inheritance: Customer inherits common fields and validation from User
public class Customer extends User {

    public Customer(String userId, String name, String email, String phone, String password) {
        super(userId, name, email, phone, password);
    }

    @Override
    public String getRole() {
        return "CUSTOMER";
    }
}
