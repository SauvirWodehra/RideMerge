package com.sauvir.Airport.api;

import java.math.BigDecimal;
import java.time.Instant;

public record RideRequestDetailResponse(
    Long requestId,
    Long passengerId,
    String status,
    double originLat,
    double originLng,
    double destLat,
    double destLng,
    int seats,
    int luggageUnits,
    double detourTolerance,
    Instant pickupTime,
    Instant timeWindowStart,
    Long groupId,
    BigDecimal fare
) {
}
