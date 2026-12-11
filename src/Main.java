import gui.LoginWindow;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

// Entry point for Smart Hotel Reservation & Room Allocation System (CSE222 OOP Lab)
public class Main {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        SwingUtilities.invokeLater(() -> new LoginWindow().setVisible(true));
    }
}
