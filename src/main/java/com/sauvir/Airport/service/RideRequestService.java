package com.sauvir.Airport.service;

import com.sauvir.Airport.domain.GroupStatus;
import com.sauvir.Airport.domain.RequestStatus;
import com.sauvir.Airport.domain.RideGroup;
import com.sauvir.Airport.domain.RideGroupMember;
import com.sauvir.Airport.domain.RideRequest;
import com.sauvir.Airport.repository.RideGroupMemberRepository;
import com.sauvir.Airport.repository.RideGroupRepository;
import com.sauvir.Airport.repository.RideRequestRepository;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class RideRequestService {
    private final RideRequestRepository rideRequestRepository;
    private final RideGroupRepository rideGroupRepository;
    private final RideGroupMemberRepository rideGroupMemberRepository;
    private final DetourCalculator detourCalculator;
    private final PricingService pricingService;

    public RideRequestService(
        RideRequestRepository rideRequestRepository,
        RideGroupRepository rideGroupRepository,
        RideGroupMemberRepository rideGroupMemberRepository,
        DetourCalculator detourCalculator,
        PricingService pricingService
    ) {
        this.rideRequestRepository = rideRequestRepository;
        this.rideGroupRepository = rideGroupRepository;
        this.rideGroupMemberRepository = rideGroupMemberRepository;
        this.detourCalculator = detourCalculator;
        this.pricingService = pricingService;
    }

    public RideRequest getRequest(Long requestId) {
        return rideRequestRepository.findByIdWithPassenger(requestId)
            .orElseThrow(() -> new NotFoundException("Ride request not found"));
    }

    public Optional<RideGroupMember> getMemberForRequest(Long requestId) {
        List<RideGroupMember> members = rideGroupMemberRepository.findByRideRequestId(requestId);
        if (members.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(members.getFirst());
    }

    @Transactional
    public void cancelRequest(Long requestId) {
        RideRequest request = rideRequestRepository.findByIdForUpdate(requestId)
            .orElseThrow(() -> new NotFoundException("Ride request not found"));
        if (request.getStatus() == RequestStatus.CANCELLED) {
            return;
        }

        request.setStatus(RequestStatus.CANCELLED);
        request.setUpdatedAt(Instant.now());
        rideRequestRepository.save(request);

        List<RideGroupMember> linkedMembers = rideGroupMemberRepository.findByRideRequestId(requestId);
        if (linkedMembers.isEmpty()) {
            return;
        }

        RideGroupMember member = linkedMembers.getFirst();
        RideGroup group = rideGroupRepository.findByIdForUpdate(member.getRideGroup().getId())
            .orElseThrow(() -> new NotFoundException("Ride group not found"));

        rideGroupMemberRepository.delete(member);

        List<RideGroupMember> remainingMembers = rideGroupMemberRepository.findMembersWithRequest(group.getId());
        if (remainingMembers.isEmpty()) {
            group.setStatus(GroupStatus.CANCELLED);
            group.setTotalSeats(0);
            group.setTotalLuggage(0);
            group.setUpdatedAt(Instant.now());
            rideGroupRepository.save(group);
            return;
        }

        List<RideRequest> allRequests = new ArrayList<>();
        remainingMembers.forEach(m -> allRequests.add(m.getRideRequest()));
        for (RideGroupMember remaining : remainingMembers) {
            double detour = detourRatioFor(remaining.getRideRequest(), allRequests);
            remaining.setDetourRatio(detour);
            remaining.setFare(pricingService.calculateFare(
                detourCalculator.directDistanceKm(remaining.getRideRequest()),
                allRequests.size()
            ));
        }
        rideGroupMemberRepository.saveAll(remainingMembers);

        int seats = remainingMembers.stream().mapToInt(m -> m.getRideRequest().getSeats()).sum();
        int luggage = remainingMembers.stream().mapToInt(m -> m.getRideRequest().getLuggageUnits()).sum();
        group.setTotalSeats(seats);
        group.setTotalLuggage(luggage);
        group.setUpdatedAt(Instant.now());
        rideGroupRepository.save(group);
    }

    private double detourRatioFor(RideRequest request, List<RideRequest> allRequests) {
        List<RideRequest> others = new ArrayList<>(allRequests);
        others.remove(request);
        return detourCalculator.detourRatio(others, request);
    }
}
