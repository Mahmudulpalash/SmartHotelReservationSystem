package pricing;

import java.time.LocalDate;

// Polymorphism: High demand (>=50% booked) +20%, Low demand (<30% booked) -10%
public class OccupancyPricing implements PricingStrategy {

    public double getMultiplier(double occupancyRate) {
        if (occupancyRate >= 0.50) {
            return 1.20; // High demand
        }
        if (occupancyRate < 0.30) {
            return 0.90; // Low demand discount
        }
        return 1.00;     // Normal demand
    }

    @Override
    public double calculatePrice(double basePrice, long nights, LocalDate checkIn, double occupancyRate) {
        double total = basePrice * nights * getMultiplier(occupancyRate);
        return Math.round(total * 100.0) / 100.0;
    }

    @Override
    public String getStrategyName() {
        return "Occupancy-Based Pricing";
    }

    @Override
    public String toString() {
        return getStrategyName();
    }
}
