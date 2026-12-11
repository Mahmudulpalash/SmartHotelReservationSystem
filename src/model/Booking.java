package model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

// Encapsulation: Connects a User, a Room, dates, pricing, and refund details
public class Booking {
    private String bookingId;
    private String userName;
    private String userEmail;
    private int roomId;
    private String roomNumber;
    private String roomType;
    private LocalDate startDate;
    private LocalDate endDate;
    private double totalAmount;
    private double refundAmount;
    private String pricingStrategy;
    private String status;        // CONFIRMED, CHECKED_IN, CHECKED_OUT, CANCELLED
    private String paymentStatus; // PAID, REFUNDED, PARTIALLY_REFUNDED

    public Booking(String bookingId, String userName, String userEmail,
                   int roomId, String roomNumber, String roomType,
                   LocalDate startDate, LocalDate endDate,
                   double totalAmount, double refundAmount,
                   String pricingStrategy, String status, String paymentStatus) {
        this.bookingId = bookingId;
        this.userName = userName;
        this.userEmail = userEmail;
        this.roomId = roomId;
        this.roomNumber = roomNumber;
        this.roomType = roomType;
        this.startDate = startDate;
        this.endDate = endDate;
        this.totalAmount = totalAmount;
        this.refundAmount = refundAmount;
        this.pricingStrategy = pricingStrategy;
        this.status = status;
        this.paymentStatus = paymentStatus;
    }

    public long getNights() {
        return ChronoUnit.DAYS.between(startDate, endDate);
    }

    // Generates a clean text invoice for Guest / Receptionist
    public String generateInvoice() {
        return "===========================================\n"
             + "        DIU SMART GRAND HOTEL INVOICE      \n"
             + "===========================================\n"
             + "Booking ID     : " + bookingId + "\n"
             + "Guest Name     : " + userName + " (" + userEmail + ")\n"
             + "Room           : Room " + roomNumber + " (" + roomType + ")\n"
             + "Check-In       : " + startDate + "\n"
             + "Check-Out      : " + endDate + " (" + getNights() + " night/s)\n"
             + "Pricing Rule   : " + pricingStrategy + "\n"
             + "Total Paid     : BDT " + String.format("%.2f", totalAmount) + "\n"
             + "Refund Issued  : BDT " + String.format("%.2f", refundAmount) + "\n"
             + "Booking Status : " + status + "\n"
             + "Payment Status : " + paymentStatus + "\n"
             + "===========================================\n"
             + "Refund Policy: >=7 days: 100% | 3-6 days: 50% | <3 days: 0%\n";
    }

    public String getBookingId() { return bookingId; }
    public String getUserName() { return userName; }
    public String getUserEmail() { return userEmail; }
    public int getRoomId() { return roomId; }
    public String getRoomNumber() { return roomNumber; }
    public String getRoomType() { return roomType; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public double getTotalAmount() { return totalAmount; }
    public double getRefundAmount() { return refundAmount; }
    public String getPricingStrategy() { return pricingStrategy; }
    public String getStatus() { return status; }
    public String getPaymentStatus() { return paymentStatus; }
}
