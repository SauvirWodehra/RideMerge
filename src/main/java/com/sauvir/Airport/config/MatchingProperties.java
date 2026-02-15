package com.sauvir.Airport.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "airport.matching")
public record MatchingProperties(
    int timeWindowMinutes,
    int maxSeats,
    int maxLuggage,
    double baseFare,
    double perKmRate,
    double surgeMultiplier,
    double poolingDiscount
) {
}
