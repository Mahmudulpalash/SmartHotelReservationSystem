package exception;

// Thrown when no room is free or a double-booking conflict is detected
public class RoomUnavailableException extends Exception {
    public RoomUnavailableException(String message) {
        super(message);
    }
}
