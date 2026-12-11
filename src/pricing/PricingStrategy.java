package pricing;

import java.time.LocalDate;

// Interface & Polymorphism: Different pricing rules implement this common interface
public interface PricingStrategy {
    double calculatePrice(double basePrice, long nights, LocalDate checkIn, double occupancyRate);
    String getStrategyName();
}
