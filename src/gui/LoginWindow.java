package gui;

import database.HotelDatabase;
import model.Customer;
import model.User;

import javax.swing.*;
import java.awt.*;

/**
 * Simple Swing Login & Guest Registration screen.
 */
public class LoginWindow extends JFrame {

    private final HotelDatabase db = new HotelDatabase();

    private final JTextField emailField = new JTextField("admin@smarthotel.com", 20);
    private final JPasswordField passwordField = new JPasswordField("admin123", 20);

    public LoginWindow() {
        setTitle("Smart Hotel System - Login");
        setSize(450, 340);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        // Top Title Banner
        JLabel title = new JLabel("Smart Hotel Reservation System", SwingConstants.CENTER);
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(Color.WHITE);
        title.setOpaque(true);
        title.setBackground(new Color(25, 72, 136));
        title.setBorder(BorderFactory.createEmptyBorder(14, 10, 14, 10));
        add(title, BorderLayout.NORTH);

        // Center Form
        JPanel form = new JPanel(new GridLayout(4, 2, 8, 10));
        form.setBorder(BorderFactory.createEmptyBorder(20, 30, 10, 30));

        form.add(new JLabel("Email:"));
        form.add(emailField);
        form.add(new JLabel("Password:"));
        form.add(passwordField);

        JButton loginBtn = new JButton("Sign In");
        JButton registerBtn = new JButton("Register Guest");
        form.add(loginBtn);
        form.add(registerBtn);

        JButton adminDemoBtn = new JButton("Admin Demo");
        JButton guestDemoBtn = new JButton("Guest Demo");
        form.add(adminDemoBtn);
        form.add(guestDemoBtn);

        add(form, BorderLayout.CENTER);

        // Footer hint
        JLabel hint = new JLabel("Admin: admin@smarthotel.com / admin123  |  Guest: palash@diu.edu.bd / 1234", SwingConstants.CENTER);
        hint.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        hint.setBorder(BorderFactory.createEmptyBorder(0, 10, 12, 10));
        add(hint, BorderLayout.SOUTH);

        // Button Actions
        loginBtn.addActionListener(e -> handleLogin());
        registerBtn.addActionListener(e -> handleRegister());
        adminDemoBtn.addActionListener(e -> {
            emailField.setText("admin@smarthotel.com");
            passwordField.setText("admin123");
        });
        guestDemoBtn.addActionListener(e -> {
            emailField.setText("palash@diu.edu.bd");
            passwordField.setText("1234");
        });
    }

    private void handleLogin() {
        try {
            User user = db.login(emailField.getText(), new String(passwordField.getPassword()));
            if (user == null) {
                JOptionPane.showMessageDialog(this, "Invalid email or password!", "Login Failed", JOptionPane.ERROR_MESSAGE);
                return;
            }
            new HotelDashboard(user, db).setVisible(true);
            dispose();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Database Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleRegister() {
        JTextField nameF = new JTextField();
        JTextField mailF = new JTextField();
        JTextField phoneF = new JTextField();
        JPasswordField passF = new JPasswordField();

        Object[] fields = {
                "Full Name:", nameF,
                "Email:", mailF,
                "Phone:", phoneF,
                "Password (min 4 chars):", passF
        };

        int choice = JOptionPane.showConfirmDialog(this, fields, "Register New Guest", JOptionPane.OK_CANCEL_OPTION);
        if (choice == JOptionPane.OK_OPTION) {
            try {
                Customer customer = db.registerCustomer(
                        nameF.getText(), mailF.getText(), phoneF.getText(), new String(passF.getPassword()));
                JOptionPane.showMessageDialog(this, "Account created! Welcome, " + customer.getName());
                new HotelDashboard(customer, db).setVisible(true);
                dispose();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Registration Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}
