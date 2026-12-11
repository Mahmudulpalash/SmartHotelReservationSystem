package pricing;

import java.time.LocalDate;

// Simple base pricing: basePrice x nights
public class StandardPricing implements PricingStrategy {

    @Override
    public double calculatePrice(double basePrice, long nights, LocalDate checkIn, double occupancyRate) {
        return Math.round(basePrice * nights * 100.0) / 100.0;
    }

    @Override
    public String getStrategyName() {
        return "Standard Base Rate";
    }

    @Override
    public String toString() {
        return getStrategyName();
    }
}
