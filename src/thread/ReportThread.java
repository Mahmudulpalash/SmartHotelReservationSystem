package thread;

import database.HotelDatabase;
import model.Booking;
import model.Room;

import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import java.util.List;

/**
 * Multithreading Example: Runs summary report generation on a separate background Thread
 * so the Swing GUI stays responsive and never freezes.
 */
public class ReportThread extends Thread {

    private final HotelDatabase db;
    private final JTextArea outputArea;

    public ReportThread(HotelDatabase db, JTextArea outputArea) {
        this.db = db;
        this.outputArea = outputArea;
    }

    @Override
    public void run() {
        try {
            long start = System.currentTimeMillis();

            List<Room> rooms = db.getAllRooms();
            List<Booking> bookings = db.getBookings(null);

            int available = 0, occupied = 0, maintenance = 0;
            for (Room r : rooms) {
                if (r.getStatus().equals("AVAILABLE")) available++;
                else if (r.getStatus().equals("OCCUPIED")) occupied++;
                else maintenance++;
            }

            int confirmed = 0, cancelled = 0;
            double totalRevenue = 0, totalRefunds = 0;
            for (Booking b : bookings) {
                if (b.getStatus().equals("CONFIRMED")) confirmed++;
                if (b.getStatus().equals("CANCELLED")) cancelled++;
                totalRevenue += b.getTotalAmount();
                totalRefunds += b.getRefundAmount();
            }

            long timeMs = System.currentTimeMillis() - start;

            String report = "===================================================\n"
                          + "      SMART HOTEL OCCUPANCY & REVENUE REPORT       \n"
                          + "===================================================\n"
                          + "Executed On Thread : " + Thread.currentThread().getName() + "\n"
                          + "Response Time      : " + timeMs + " ms\n\n"
                          + "Total Rooms        : " + rooms.size() + "\n"
                          + "  - Available      : " + available + "\n"
                          + "  - Occupied       : " + occupied + "\n"
                          + "  - Maintenance    : " + maintenance + "\n\n"
                          + "Total Reservations : " + bookings.size() + "\n"
                          + "  - Confirmed      : " + confirmed + "\n"
                          + "  - Cancelled      : " + cancelled + "\n\n"
                          + "Gross Bookings     : BDT " + String.format("%.2f", totalRevenue) + "\n"
                          + "Total Refunds      : BDT " + String.format("%.2f", totalRefunds) + "\n"
                          + "Net Revenue        : BDT " + String.format("%.2f", totalRevenue - totalRefunds) + "\n"
                          + "===================================================\n";

            // Safely update the Swing UI from the background thread
            SwingUtilities.invokeLater(() -> outputArea.setText(report));

        } catch (Exception e) {
            SwingUtilities.invokeLater(() -> outputArea.setText("Error generating report: " + e.getMessage()));
        }
    }
}
