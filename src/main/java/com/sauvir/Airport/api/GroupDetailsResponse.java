package com.sauvir.Airport.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record GroupDetailsResponse(
    Long groupId,
    String status,
    Long cabId,
    int totalSeats,
    int totalLuggage,
    Instant timeWindowStart,
    List<GroupMemberResponse> members
) {
    public record GroupMemberResponse(
        Long requestId,
        Long passengerId,
        double detourRatio,
        BigDecimal fare
    ) {
    }
}
