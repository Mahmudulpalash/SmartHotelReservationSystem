package exception;

// Thrown when a booking ID does not exist in the database
public class BookingNotFoundException extends Exception {
    public BookingNotFoundException(String message) {
        super(message);
    }
}
