package com.sauvir.Airport.api;

import com.sauvir.Airport.domain.RideGroupMember;
import com.sauvir.Airport.domain.RideRequest;
import com.sauvir.Airport.service.MatchingService;
import com.sauvir.Airport.service.RideRequestService;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/requests")
public class RideRequestController {
    private final MatchingService matchingService;
    private final RideRequestService rideRequestService;

    public RideRequestController(MatchingService matchingService, RideRequestService rideRequestService) {
        this.matchingService = matchingService;
        this.rideRequestService = rideRequestService;
    }

    @PostMapping
    public RideRequestResponse createRequest(@Valid @RequestBody RideRequestCreateRequest request) {
        RideGroupMember member = matchingService.createAndAssign(request);
        return new RideRequestResponse(
            member.getRideRequest().getId(),
            member.getRideGroup().getId(),
            member.getRideRequest().getStatus().name(),
            member.getFare(),
            member.getRideRequest().getTimeWindowStart()
        );
    }

    @GetMapping("/{id}")
    public RideRequestDetailResponse getRequest(@PathVariable("id") Long id) {
        RideRequest request = rideRequestService.getRequest(id);
        RideGroupMember member = rideRequestService.getMemberForRequest(id).orElse(null);
        BigDecimal fare = member == null ? null : member.getFare();
        Long groupId = member == null ? null : member.getRideGroup().getId();
        return new RideRequestDetailResponse(
            request.getId(),
            request.getPassenger().getId(),
            request.getStatus().name(),
            request.getOriginLat(),
            request.getOriginLng(),
            request.getDestLat(),
            request.getDestLng(),
            request.getSeats(),
            request.getLuggageUnits(),
            request.getDetourTolerance(),
            request.getPickupTime(),
            request.getTimeWindowStart(),
            groupId,
            fare
        );
    }

    @PostMapping("/{id}/cancel")
    public RideRequestResponse cancel(@PathVariable("id") Long id) {
        rideRequestService.cancelRequest(id);
        RideRequest request = rideRequestService.getRequest(id);
        return new RideRequestResponse(
            request.getId(),
            null,
            request.getStatus().name(),
            null,
            request.getTimeWindowStart()
        );
    }
}
