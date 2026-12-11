package pricing;

import java.time.LocalDate;

// Polymorphism: Combines both Seasonal and Occupancy multipliers together
public class DynamicPricing implements PricingStrategy {

    private final SeasonalPricing seasonal = new SeasonalPricing();
    private final OccupancyPricing occupancy = new OccupancyPricing();

    @Override
    public double calculatePrice(double basePrice, long nights, LocalDate checkIn, double occupancyRate) {
        double seasonMult = seasonal.getMultiplier(checkIn);
        double occMult = occupancy.getMultiplier(occupancyRate);
        double total = basePrice * nights * seasonMult * occMult;
        return Math.round(total * 100.0) / 100.0;
    }

    @Override
    public String getStrategyName() {
        return "Dynamic (Seasonal + Occupancy)";
    }

    @Override
    public String toString() {
        return getStrategyName();
    }
}
