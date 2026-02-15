package com.sauvir.Airport.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record RideRequestCreateRequest(
    @NotNull Long passengerId,
    @Min(-90) @Max(90) double originLat,
    @Min(-180) @Max(180) double originLng,
    @Min(-90) @Max(90) double destLat,
    @Min(-180) @Max(180) double destLng,
    @Min(1) int seats,
    @Min(0) int luggageUnits,
    @Min(0) @Max(1) double detourTolerance,
    @NotNull Instant pickupTime
) {
}
