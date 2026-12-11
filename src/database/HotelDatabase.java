package database;

import exception.BookingNotFoundException;
import exception.InvalidDateException;
import exception.RoomUnavailableException;
import model.Admin;
import model.Booking;
import model.Customer;
import model.Room;
import model.User;
import pricing.PricingStrategy;

import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Single clean JDBC class handling all MySQL operations, date validation,
 * automatic room allocation, conflict prevention (synchronized + transactions),
 * and cancellation refund calculation.
 */
public class HotelDatabase {

    // XAMPP default MySQL credentials
    private static final String URL = "jdbc:mysql://localhost:3306/smart_hotel_db?useSSL=false&allowPublicKeyRetrieval=true";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "";

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, DB_USER, DB_PASS);
    }

    // -------------------- 1. USER LOGIN & REGISTRATION --------------------

    public User login(String email, String password) throws SQLException {
        String sql = "SELECT * FROM users WHERE email = ? AND password = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email.trim().toLowerCase());
            ps.setString(2, password);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                String id = rs.getString("user_id");
                String name = rs.getString("name");
                String mail = rs.getString("email");
                String phone = rs.getString("phone");
                String pass = rs.getString("password");
                String role = rs.getString("role");

                // Polymorphism: returns Admin or Customer as a User reference
                if (role.equalsIgnoreCase("ADMIN")) {
                    return new Admin(id, name, mail, phone, pass);
                } else {
                    return new Customer(id, name, mail, phone, pass);
                }
            }
        }
        return null;
    }

    public Customer registerCustomer(String name, String email, String phone, String password) throws SQLException {
        String id = "USR-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        Customer customer = new Customer(id, name, email, phone, password);

        String sql = "INSERT INTO users (user_id, name, email, phone, password, role) VALUES (?, ?, ?, ?, ?, 'CUSTOMER')";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, customer.getUserId());
            ps.setString(2, customer.getName());
            ps.setString(3, customer.getEmail());
            ps.setString(4, customer.getPhone());
            ps.setString(5, customer.getPassword());
            ps.executeUpdate();
        }
        return customer;
    }

    // -------------------- 2. DATE VALIDATION & ROOM SEARCH --------------------

    public void validateDates(LocalDate checkIn, LocalDate checkOut) throws InvalidDateException {
        if (checkIn == null || checkOut == null) {
            throw new InvalidDateException("Both Check-In and Check-Out dates are required.");
        }
        if (checkIn.isBefore(LocalDate.now())) {
            throw new InvalidDateException("Check-In date cannot be in the past.");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new InvalidDateException("Check-Out date must be after Check-In date.");
        }
    }

    public List<Room> getAllRooms() throws SQLException {
        List<Room> list = new ArrayList<>();
        String sql = "SELECT r.room_id, r.room_number, r.type_code, r.floor, r.status, rt.base_price, rt.max_capacity "
                   + "FROM rooms r JOIN room_types rt ON r.type_code = rt.type_code "
                   + "ORDER BY r.floor, r.room_number";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRoom(rs));
            }
        }
        return list;
    }

    // Finds rooms that are NOT in maintenance and have NO overlapping booking on these dates
    public List<Room> getAvailableRooms(LocalDate checkIn, LocalDate checkOut, String roomType)
            throws InvalidDateException, SQLException {
        validateDates(checkIn, checkOut);
        List<Room> list = new ArrayList<>();

        String sql = "SELECT r.room_id, r.room_number, r.type_code, r.floor, r.status, rt.base_price, rt.max_capacity "
                   + "FROM rooms r JOIN room_types rt ON r.type_code = rt.type_code "
                   + "WHERE r.status <> 'MAINTENANCE' "
                   + (roomType != null && !roomType.equals("ALL") ? "AND r.type_code = ? " : "")
                   + "AND r.room_id NOT IN ("
                   + "    SELECT room_id FROM reservations "
                   + "    WHERE status IN ('CONFIRMED', 'CHECKED_IN') "
                   + "      AND start_date < ? AND end_date > ?"
                   + ") ORDER BY r.floor, r.room_number";

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            if (roomType != null && !roomType.equals("ALL")) {
                ps.setString(idx++, roomType);
            }
            ps.setDate(idx++, Date.valueOf(checkOut));
            ps.setDate(idx, Date.valueOf(checkIn));

            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(mapRoom(rs));
            }
        }
        return list;
    }

    public double getOccupancyRate(LocalDate checkIn, LocalDate checkOut) throws SQLException {
        int totalRooms = 0;
        int bookedRooms = 0;

        try (Connection conn = getConnection()) {
            ResultSet r1 = conn.prepareStatement("SELECT COUNT(*) FROM rooms WHERE status <> 'MAINTENANCE'").executeQuery();
            if (r1.next()) totalRooms = r1.getInt(1);
            if (totalRooms == 0) return 0.0;

            String bookedSql = "SELECT COUNT(DISTINCT room_id) FROM reservations "
                             + "WHERE status IN ('CONFIRMED', 'CHECKED_IN') AND start_date < ? AND end_date > ?";
            PreparedStatement ps = conn.prepareStatement(bookedSql);
            ps.setDate(1, Date.valueOf(checkOut));
            ps.setDate(2, Date.valueOf(checkIn));
            ResultSet r2 = ps.executeQuery();
            if (r2.next()) bookedRooms = r2.getInt(1);
        }
        return (double) bookedRooms / totalRooms;
    }

    // -------------------- 3. BOOKING & AUTO-ALLOCATION (Thread-Safe + Transaction) --------------------

    // synchronized prevents two threads from booking the exact same room at the same time
    public synchronized Booking bookRoom(User user, Room room, LocalDate checkIn, LocalDate checkOut,
                                         PricingStrategy strategy)
            throws InvalidDateException, RoomUnavailableException, SQLException {

        validateDates(checkIn, checkOut);

        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false); // Start database transaction

            try {
                // Step 1: Double-check for booking conflict inside the transaction
                String checkSql = "SELECT COUNT(*) FROM reservations WHERE room_id = ? "
                                + "AND status IN ('CONFIRMED', 'CHECKED_IN') "
                                + "AND start_date < ? AND end_date > ?";
                PreparedStatement checkPs = conn.prepareStatement(checkSql);
                checkPs.setInt(1, room.getRoomId());
                checkPs.setDate(2, Date.valueOf(checkOut));
                checkPs.setDate(3, Date.valueOf(checkIn));
                ResultSet rs = checkPs.executeQuery();
                if (rs.next() && rs.getInt(1) > 0) {
                    conn.rollback();
                    throw new RoomUnavailableException("Room " + room.getRoomNumber() + " is already booked on these dates!");
                }

                // Step 2: Calculate price polymorphically using the chosen PricingStrategy
                long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
                double occupancy = getOccupancyRate(checkIn, checkOut);
                double totalAmount = strategy.calculatePrice(room.getBasePrice(), nights, checkIn, occupancy);

                String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
                String bookingId = "BKG-" + suffix;
                String paymentId = "PAY-" + suffix;

                // Step 3: Insert into reservations table
                String resSql = "INSERT INTO reservations "
                              + "(booking_id, user_id, room_id, start_date, end_date, total_amount, pricing_strategy, pricing_breakdown, status) "
                              + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'CONFIRMED')";
                PreparedStatement resPs = conn.prepareStatement(resSql);
                resPs.setString(1, bookingId);
                resPs.setString(2, user.getUserId());
                resPs.setInt(3, room.getRoomId());
                resPs.setDate(4, Date.valueOf(checkIn));
                resPs.setDate(5, Date.valueOf(checkOut));
                resPs.setDouble(6, totalAmount);
                resPs.setString(7, strategy.getStrategyName());
                resPs.setString(8, nights + " night(s) using " + strategy.getStrategyName());
                resPs.executeUpdate();

                // Step 4: Insert into payments table
                String paySql = "INSERT INTO payments (payment_id, booking_id, amount, refund_amount, status, payment_time) "
                              + "VALUES (?, ?, ?, 0.00, 'PAID', ?)";
                PreparedStatement payPs = conn.prepareStatement(paySql);
                payPs.setString(1, paymentId);
                payPs.setString(2, bookingId);
                payPs.setDouble(3, totalAmount);
                payPs.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now()));
                payPs.executeUpdate();

                conn.commit(); // Save both inserts together

                return new Booking(bookingId, user.getName(), user.getEmail(),
                        room.getRoomId(), room.getRoomNumber(), room.getType(),
                        checkIn, checkOut, totalAmount, 0.0,
                        strategy.getStrategyName(), "CONFIRMED", "PAID");

            } catch (Exception e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // Automatically picks the first available room of the requested category and books it
    public synchronized Booking autoAllocateAndBook(User user, String roomType, LocalDate checkIn,
                                                    LocalDate checkOut, PricingStrategy strategy)
            throws InvalidDateException, RoomUnavailableException, SQLException {

        List<Room> available = getAvailableRooms(checkIn, checkOut, roomType);
        if (available.isEmpty()) {
            throw new RoomUnavailableException("No available rooms found for the selected dates.");
        }
        return bookRoom(user, available.get(0), checkIn, checkOut, strategy);
    }

    // -------------------- 4. CANCELLATION & REFUND CALCULATION --------------------

    public double calculateRefund(LocalDate checkInDate, double totalAmount) {
        long daysLeft = ChronoUnit.DAYS.between(LocalDate.now(), checkInDate);
        if (daysLeft >= 7) {
            return totalAmount;                          // 100% refund
        } else if (daysLeft >= 3) {
            return Math.round(totalAmount * 50.0) / 100.0; // 50% refund
        } else {
            return 0.0;                                  // 0% refund
        }
    }

    public synchronized double cancelBooking(String bookingId)
            throws BookingNotFoundException, SQLException {

        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try {
                PreparedStatement findPs = conn.prepareStatement(
                        "SELECT start_date, total_amount, status FROM reservations WHERE booking_id = ?");
                findPs.setString(1, bookingId);
                ResultSet rs = findPs.executeQuery();

                if (!rs.next()) {
                    throw new BookingNotFoundException("Booking " + bookingId + " not found.");
                }
                String currentStatus = rs.getString("status");
                if (!currentStatus.equals("CONFIRMED")) {
                    throw new SQLException("Only CONFIRMED bookings can be cancelled (Current: " + currentStatus + ").");
                }

                LocalDate startDate = rs.getDate("start_date").toLocalDate();
                double totalAmount = rs.getDouble("total_amount");
                double refund = calculateRefund(startDate, totalAmount);

                String payStatus = (refund == totalAmount) ? "REFUNDED"
                                 : (refund > 0 ? "PARTIALLY_REFUNDED" : "PAID");

                PreparedStatement updRes = conn.prepareStatement(
                        "UPDATE reservations SET status = 'CANCELLED' WHERE booking_id = ?");
                updRes.setString(1, bookingId);
                updRes.executeUpdate();

                PreparedStatement updPay = conn.prepareStatement(
                        "UPDATE payments SET refund_amount = ?, status = ? WHERE booking_id = ?");
                updPay.setDouble(1, refund);
                updPay.setString(2, payStatus);
                updPay.setString(3, bookingId);
                updPay.executeUpdate();

                conn.commit();
                return refund;
            } catch (Exception e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // -------------------- 5. ADMIN: CHECK-IN, CHECK-OUT, ROOM MANAGEMENT --------------------

    public void handleCheckInOrOut(String bookingId, int roomId, boolean isCheckIn) throws SQLException {
        String newBookingStatus = isCheckIn ? "CHECKED_IN" : "CHECKED_OUT";
        String newRoomStatus = isCheckIn ? "OCCUPIED" : "AVAILABLE";

        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try {
                PreparedStatement ps1 = conn.prepareStatement("UPDATE reservations SET status = ? WHERE booking_id = ?");
                ps1.setString(1, newBookingStatus);
                ps1.setString(2, bookingId);
                ps1.executeUpdate();

                PreparedStatement ps2 = conn.prepareStatement("UPDATE rooms SET status = ? WHERE room_id = ?");
                ps2.setString(1, newRoomStatus);
                ps2.setInt(2, roomId);
                ps2.executeUpdate();

                conn.commit();
            } catch (Exception e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public void addRoom(String roomNumber, String typeCode, int floor) throws SQLException {
        String sql = "INSERT INTO rooms (hotel_id, room_number, type_code, floor, status) VALUES ('HTL-001', ?, ?, ?, 'AVAILABLE')";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, roomNumber.trim());
            ps.setString(2, typeCode);
            ps.setInt(3, floor);
            ps.executeUpdate();
        }
    }

    public void updateRoomStatus(int roomId, String newStatus) throws SQLException {
        String sql = "UPDATE rooms SET status = ? WHERE room_id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newStatus);
            ps.setInt(2, roomId);
            ps.executeUpdate();
        }
    }

    // Fetches either all bookings (if userId is null -> Admin) or only one user's bookings
    public List<Booking> getBookings(String userId) throws SQLException {
        List<Booking> list = new ArrayList<>();
        String sql = "SELECT res.booking_id, u.name, u.email, r.room_id, r.room_number, r.type_code, "
                   + "res.start_date, res.end_date, res.total_amount, res.pricing_strategy, res.status, "
                   + "IFNULL(p.refund_amount, 0) AS refund_amount, IFNULL(p.status, 'PAID') AS pay_status "
                   + "FROM reservations res "
                   + "JOIN users u ON res.user_id = u.user_id "
                   + "JOIN rooms r ON res.room_id = r.room_id "
                   + "LEFT JOIN payments p ON res.booking_id = p.booking_id "
                   + (userId != null ? "WHERE res.user_id = ? " : "")
                   + "ORDER BY res.created_at DESC";

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (userId != null) {
                ps.setString(1, userId);
            }
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new Booking(
                        rs.getString("booking_id"),
                        rs.getString("name"),
                        rs.getString("email"),
                        rs.getInt("room_id"),
                        rs.getString("room_number"),
                        rs.getString("type_code"),
                        rs.getDate("start_date").toLocalDate(),
                        rs.getDate("end_date").toLocalDate(),
                        rs.getDouble("total_amount"),
                        rs.getDouble("refund_amount"),
                        rs.getString("pricing_strategy"),
                        rs.getString("status"),
                        rs.getString("pay_status")
                ));
            }
        }
        return list;
    }

    private Room mapRoom(ResultSet rs) throws SQLException {
        return new Room(
                rs.getInt("room_id"),
                rs.getString("room_number"),
                rs.getString("type_code"),
                rs.getInt("floor"),
                rs.getDouble("base_price"),
                rs.getInt("max_capacity"),
                rs.getString("status")
        );
    }
}
