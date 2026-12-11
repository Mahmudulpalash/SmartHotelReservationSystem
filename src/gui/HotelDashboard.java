package gui;

import database.HotelDatabase;
import model.Admin;
import model.Booking;
import model.Room;
import model.User;
import pricing.DynamicPricing;
import pricing.OccupancyPricing;
import pricing.PricingStrategy;
import pricing.SeasonalPricing;
import pricing.StandardPricing;
import thread.ReportThread;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Clean main application window with 3 simple tabs:
 *  1. Search & Book Room (Date-wise search, Dynamic Pricing, Auto-Allocation)
 *  2. Reservations (View bookings, Invoice, Cancel & Refund, Admin Check-In/Out)
 *  3. Admin Panel (Manage Rooms + Background Multithreaded Report)
 */
public class HotelDashboard extends JFrame {

    private final User currentUser;
    private final HotelDatabase db;

    // Tab 1 components (Search & Book)
    private JTextField checkInField, checkOutField;
    private JComboBox<String> roomTypeBox;
    private JComboBox<PricingStrategy> strategyBox;
    private DefaultTableModel availRoomModel;
    private JTable availRoomTable;
    private List<Room> availableRooms = new ArrayList<>();

    // Tab 2 components (Bookings)
    private DefaultTableModel bookingModel;
    private JTable bookingTable;
    private List<Booking> currentBookings = new ArrayList<>();

    // Tab 3 components (Admin Rooms & Report)
    private DefaultTableModel allRoomsModel;
    private JTable allRoomsTable;
    private List<Room> allRooms = new ArrayList<>();

    public HotelDashboard(User currentUser, HotelDatabase db) {
        this.currentUser = currentUser;
        this.db = db;

        setTitle("Smart Hotel System - " + currentUser.getName() + " (" + currentUser.getRole() + ")");
        setSize(980, 620);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // Top Bar
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(new Color(25, 72, 136));
        topBar.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));

        JLabel header = new JLabel("DIU Smart Grand Hotel  |  Welcome, " + currentUser.getName() + " [" + currentUser.getRole() + "]");
        header.setFont(new Font("Segoe UI", Font.BOLD, 16));
        header.setForeground(Color.WHITE);

        JButton logoutBtn = new JButton("Logout");
        logoutBtn.addActionListener(e -> {
            new LoginWindow().setVisible(true);
            dispose();
        });

        topBar.add(header, BorderLayout.WEST);
        topBar.add(logoutBtn, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        // Tabs
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Search & Book Room", buildSearchBookTab());
        tabs.addTab(currentUser instanceof Admin ? "All Reservations (Reception)" : "My Reservations", buildBookingsTab());

        // Only Admin sees the Room Management & Report tab
        if (currentUser instanceof Admin) {
            tabs.addTab("Admin: Rooms & Reports", buildAdminTab());
        }

        add(tabs, BorderLayout.CENTER);

        // Load initial data
        searchRooms();
        loadBookings();
        if (currentUser instanceof Admin) {
            loadAllRooms();
        }
    }

    // ==================== TAB 1: SEARCH & BOOK ====================

    private JPanel buildSearchBookTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel controls = new JPanel(new GridLayout(2, 1, 6, 6));

        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT));
        checkInField = new JTextField(LocalDate.now().plusDays(2).toString(), 10);
        checkOutField = new JTextField(LocalDate.now().plusDays(5).toString(), 10);
        roomTypeBox = new JComboBox<>(new String[]{"ALL", "STANDARD", "DELUXE", "FAMILY", "SUITE"});
        JButton searchBtn = new JButton("Search Availability");
        searchBtn.addActionListener(e -> searchRooms());

        row1.add(new JLabel("Check-In (YYYY-MM-DD):"));
        row1.add(checkInField);
        row1.add(new JLabel("Check-Out:"));
        row1.add(checkOutField);
        row1.add(new JLabel("Room Type:"));
        row1.add(roomTypeBox);
        row1.add(searchBtn);

        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT));
        // Polymorphism: All 4 classes implement PricingStrategy
        strategyBox = new JComboBox<>(new PricingStrategy[]{
                new DynamicPricing(),
                new SeasonalPricing(),
                new OccupancyPricing(),
                new StandardPricing()
        });
        JButton autoBookBtn = new JButton("Auto-Allocate & Book");
        JButton bookSelectedBtn = new JButton("Book Selected Room");

        autoBookBtn.addActionListener(e -> bookRoom(true));
        bookSelectedBtn.addActionListener(e -> bookRoom(false));

        row2.add(new JLabel("Pricing Strategy:"));
        row2.add(strategyBox);
        row2.add(autoBookBtn);
        row2.add(bookSelectedBtn);

        controls.add(row1);
        controls.add(row2);
        panel.add(controls, BorderLayout.NORTH);

        String[] cols = {"Room #", "Category", "Floor", "Capacity", "Base Rate (BDT)", "Status"};
        availRoomModel = new DefaultTableModel(cols, 0);
        availRoomTable = new JTable(availRoomModel);
        availRoomTable.setRowHeight(24);
        panel.add(new JScrollPane(availRoomTable), BorderLayout.CENTER);

        return panel;
    }

    private void searchRooms() {
        try {
            LocalDate in = LocalDate.parse(checkInField.getText().trim());
            LocalDate out = LocalDate.parse(checkOutField.getText().trim());
            String type = (String) roomTypeBox.getSelectedItem();

            availableRooms = db.getAvailableRooms(in, out, type);
            availRoomModel.setRowCount(0);
            for (Room r : availableRooms) {
                availRoomModel.addRow(new Object[]{
                        r.getRoomNumber(), r.getType(), "Floor " + r.getFloor(),
                        r.getMaxCapacity() + " guests", String.format("%.2f", r.getBasePrice()), r.getStatus()
                });
            }
        } catch (DateTimeParseException ex) {
            showError("Invalid date format! Use YYYY-MM-DD (e.g., 2026-12-20).");
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void bookRoom(boolean autoAllocate) {
        try {
            LocalDate in = LocalDate.parse(checkInField.getText().trim());
            LocalDate out = LocalDate.parse(checkOutField.getText().trim());
            PricingStrategy strategy = (PricingStrategy) strategyBox.getSelectedItem();

            Booking booking;
            if (autoAllocate) {
                String type = (String) roomTypeBox.getSelectedItem();
                booking = db.autoAllocateAndBook(currentUser, type, in, out, strategy);
            } else {
                int row = availRoomTable.getSelectedRow();
                if (row < 0) {
                    showError("Please select a room row first, or click 'Auto-Allocate & Book'.");
                    return;
                }
                booking = db.bookRoom(currentUser, availableRooms.get(row), in, out, strategy);
            }

            showInvoice(booking);
            searchRooms();
            loadBookings();
        } catch (DateTimeParseException ex) {
            showError("Invalid date format! Use YYYY-MM-DD.");
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    // ==================== TAB 2: RESERVATIONS & REFUNDS ====================

    private JPanel buildBookingsTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        String[] cols = {"Booking ID", "Guest", "Room", "Check-In", "Check-Out", "Total (BDT)", "Refund (BDT)", "Status"};
        bookingModel = new DefaultTableModel(cols, 0);
        bookingTable = new JTable(bookingModel);
        bookingTable.setRowHeight(24);
        panel.add(new JScrollPane(bookingTable), BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton refreshBtn = new JButton("Refresh");
        JButton invoiceBtn = new JButton("View Invoice");
        JButton cancelBtn = new JButton("Cancel & Calculate Refund");

        refreshBtn.addActionListener(e -> loadBookings());
        invoiceBtn.addActionListener(e -> {
            int row = bookingTable.getSelectedRow();
            if (row >= 0) showInvoice(currentBookings.get(row));
            else showError("Select a booking first.");
        });
        cancelBtn.addActionListener(e -> cancelSelectedBooking());

        buttons.add(refreshBtn);
        buttons.add(invoiceBtn);
        buttons.add(cancelBtn);

        // Receptionist Check-In and Check-Out controls for Admin
        if (currentUser instanceof Admin) {
            JButton checkInBtn = new JButton("Handle Check-In");
            JButton checkOutBtn = new JButton("Handle Check-Out");
            checkInBtn.addActionListener(e -> processCheckInOut(true));
            checkOutBtn.addActionListener(e -> processCheckInOut(false));
            buttons.add(checkInBtn);
            buttons.add(checkOutBtn);
        }

        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private void loadBookings() {
        try {
            // Admin sees all bookings (null); Customer sees only their own bookings
            String filterUserId = (currentUser instanceof Admin) ? null : currentUser.getUserId();
            currentBookings = db.getBookings(filterUserId);

            bookingModel.setRowCount(0);
            for (Booking b : currentBookings) {
                bookingModel.addRow(new Object[]{
                        b.getBookingId(), b.getUserName(), "Room " + b.getRoomNumber(),
                        b.getStartDate(), b.getEndDate(),
                        String.format("%.2f", b.getTotalAmount()),
                        String.format("%.2f", b.getRefundAmount()),
                        b.getStatus()
                });
            }
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void cancelSelectedBooking() {
        int row = bookingTable.getSelectedRow();
        if (row < 0) {
            showError("Please select a booking to cancel.");
            return;
        }
        Booking b = currentBookings.get(row);
        double previewRefund = db.calculateRefund(b.getStartDate(), b.getTotalAmount());

        int confirm = JOptionPane.showConfirmDialog(this,
                "Cancel booking " + b.getBookingId() + "?\nEstimated Refund: BDT " + String.format("%.2f", previewRefund),
                "Confirm Cancellation", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        try {
            double actualRefund = db.cancelBooking(b.getBookingId());
            JOptionPane.showMessageDialog(this,
                    "Booking cancelled!\nRefund Issued: BDT " + String.format("%.2f", actualRefund));
            loadBookings();
            searchRooms();
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void processCheckInOut(boolean isCheckIn) {
        int row = bookingTable.getSelectedRow();
        if (row < 0) {
            showError("Select a reservation row first.");
            return;
        }
        Booking b = currentBookings.get(row);
        try {
            db.handleCheckInOrOut(b.getBookingId(), b.getRoomId(), isCheckIn);
            JOptionPane.showMessageDialog(this, (isCheckIn ? "Checked-In" : "Checked-Out") + " successfully!");
            loadBookings();
            loadAllRooms();
            searchRooms();
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    // ==================== TAB 3: ADMIN ROOMS & MULTITHREADED REPORT ====================

    private JPanel buildAdminTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Top: Add Room form
        JPanel addPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JTextField roomNoField = new JTextField(6);
        JComboBox<String> typeBox = new JComboBox<>(new String[]{"STANDARD", "DELUXE", "FAMILY", "SUITE"});
        JTextField floorField = new JTextField("1", 3);
        JButton addRoomBtn = new JButton("Add Room");

        addRoomBtn.addActionListener(e -> {
            try {
                db.addRoom(roomNoField.getText(), (String) typeBox.getSelectedItem(), Integer.parseInt(floorField.getText().trim()));
                roomNoField.setText("");
                loadAllRooms();
                searchRooms();
                JOptionPane.showMessageDialog(this, "Room added successfully!");
            } catch (Exception ex) {
                showError("Could not add room: " + ex.getMessage());
            }
        });

        addPanel.add(new JLabel("Room #:"));
        addPanel.add(roomNoField);
        addPanel.add(new JLabel("Type:"));
        addPanel.add(typeBox);
        addPanel.add(new JLabel("Floor:"));
        addPanel.add(floorField);
        addPanel.add(addRoomBtn);
        panel.add(addPanel, BorderLayout.NORTH);

        // Center Split: Rooms Table (left) + Multithreaded Report Area (right)
        String[] cols = {"ID", "Room #", "Type", "Floor", "Rate", "Status"};
        allRoomsModel = new DefaultTableModel(cols, 0);
        allRoomsTable = new JTable(allRoomsModel);
        allRoomsTable.setRowHeight(24);

        JTextArea reportArea = new JTextArea("Click 'Generate Report (Background Thread)' to run ReportThread.");
        reportArea.setFont(new Font("Consolas", Font.PLAIN, 12));
        reportArea.setEditable(false);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                new JScrollPane(allRoomsTable), new JScrollPane(reportArea));
        split.setDividerLocation(460);
        panel.add(split, BorderLayout.CENTER);

        // Bottom: Update Room Status + Start Background Thread
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JComboBox<String> statusBox = new JComboBox<>(new String[]{"AVAILABLE", "OCCUPIED", "MAINTENANCE"});
        JButton statusBtn = new JButton("Change Selected Room Status");
        JButton reportBtn = new JButton("Generate Report (Background Thread)");

        statusBtn.addActionListener(e -> {
            int row = allRoomsTable.getSelectedRow();
            if (row < 0) {
                showError("Select a room first.");
                return;
            }
            try {
                db.updateRoomStatus(allRooms.get(row).getRoomId(), (String) statusBox.getSelectedItem());
                loadAllRooms();
                searchRooms();
            } catch (Exception ex) {
                showError(ex.getMessage());
            }
        });

        // Multithreading: starts ReportThread without blocking the GUI
        reportBtn.addActionListener(e -> {
            reportArea.setText("Generating report on a background thread...");
            new ReportThread(db, reportArea).start();
        });

        bottom.add(new JLabel("Set Status:"));
        bottom.add(statusBox);
        bottom.add(statusBtn);
        bottom.add(reportBtn);
        panel.add(bottom, BorderLayout.SOUTH);

        return panel;
    }

    private void loadAllRooms() {
        try {
            allRooms = db.getAllRooms();
            allRoomsModel.setRowCount(0);
            for (Room r : allRooms) {
                allRoomsModel.addRow(new Object[]{
                        r.getRoomId(), r.getRoomNumber(), r.getType(),
                        r.getFloor(), String.format("%.2f", r.getBasePrice()), r.getStatus()
                });
            }
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void showInvoice(Booking booking) {
        JTextArea area = new JTextArea(booking.generateInvoice());
        area.setFont(new Font("Consolas", Font.PLAIN, 13));
        area.setEditable(false);
        JOptionPane.showMessageDialog(this, new JScrollPane(area), "Invoice - " + booking.getBookingId(), JOptionPane.PLAIN_MESSAGE);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
