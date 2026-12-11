package model;

// Encapsulation: Represents a single hotel room
public class Room {
    private int roomId;
    private String roomNumber;
    private String type;       // STANDARD, DELUXE, FAMILY, SUITE
    private int floor;
    private double basePrice;
    private int maxCapacity;
    private String status;     // AVAILABLE, OCCUPIED, MAINTENANCE

    public Room(int roomId, String roomNumber, String type, int floor,
                double basePrice, int maxCapacity, String status) {
        this.roomId = roomId;
        this.roomNumber = roomNumber;
        this.type = type;
        this.floor = floor;
        setBasePrice(basePrice);
        this.maxCapacity = maxCapacity;
        this.status = status;
    }

    public int getRoomId() { return roomId; }
    public String getRoomNumber() { return roomNumber; }
    public String getType() { return type; }
    public int getFloor() { return floor; }
    public double getBasePrice() { return basePrice; }
    public int getMaxCapacity() { return maxCapacity; }
    public String getStatus() { return status; }

    public void setBasePrice(double basePrice) {
        if (basePrice <= 0) {
            throw new IllegalArgumentException("Room price must be positive.");
        }
        this.basePrice = basePrice;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
