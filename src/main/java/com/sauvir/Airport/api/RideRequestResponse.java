package com.sauvir.Airport.api;

import java.math.BigDecimal;
import java.time.Instant;

public record RideRequestResponse(
    Long requestId,
    Long groupId,
    String status,
    BigDecimal fare,
    Instant timeWindowStart
) {
}
