package exception;

// Thrown when check-in/check-out dates are invalid or in the past
public class InvalidDateException extends Exception {
    public InvalidDateException(String message) {
        super(message);
    }
}
