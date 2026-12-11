package pricing;

import java.time.LocalDate;
import java.time.Month;

// Polymorphism: Peak season (Dec, Jan, Feb, Jun, Jul) +25%, Off-peak (Apr, May, Sep) -15%
public class SeasonalPricing implements PricingStrategy {

    public double getMultiplier(LocalDate checkIn) {
        Month m = checkIn.getMonth();
        if (m == Month.DECEMBER || m == Month.JANUARY || m == Month.FEBRUARY
                || m == Month.JUNE || m == Month.JULY) {
            return 1.25; // Peak season
        }
        if (m == Month.APRIL || m == Month.MAY || m == Month.SEPTEMBER) {
            return 0.85; // Off-peak season
        }
        return 1.00;     // Regular season
    }

    @Override
    public double calculatePrice(double basePrice, long nights, LocalDate checkIn, double occupancyRate) {
        double total = basePrice * nights * getMultiplier(checkIn);
        return Math.round(total * 100.0) / 100.0;
    }

    @Override
    public String getStrategyName() {
        return "Seasonal Pricing";
    }

    @Override
    public String toString() {
        return getStrategyName();
    }
}
