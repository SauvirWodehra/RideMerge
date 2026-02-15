package com.sauvir.Airport.service;

import com.sauvir.Airport.config.MatchingProperties;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Service;

@Service
public class PricingService {
    private final MatchingProperties properties;

    public PricingService(MatchingProperties properties) {
        this.properties = properties;
    }

    public BigDecimal calculateFare(double distanceKm, int groupSize) {
        double base = properties.baseFare();
        double distanceComponent = distanceKm * properties.perKmRate();
        double pooledDiscount = Math.min(properties.poolingDiscount() * Math.max(groupSize - 1, 0), 0.6);
        double fare = (base + distanceComponent) * properties.surgeMultiplier() * (1 - pooledDiscount);
        return BigDecimal.valueOf(fare).setScale(2, RoundingMode.HALF_UP);
    }
}
