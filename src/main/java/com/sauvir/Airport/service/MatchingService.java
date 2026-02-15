package com.sauvir.Airport.service;

import com.sauvir.Airport.api.RideRequestCreateRequest;
import com.sauvir.Airport.config.MatchingProperties;
import com.sauvir.Airport.domain.Cab;
import com.sauvir.Airport.domain.GroupStatus;
import com.sauvir.Airport.domain.Passenger;
import com.sauvir.Airport.domain.RequestStatus;
import com.sauvir.Airport.domain.RideGroup;
import com.sauvir.Airport.domain.RideGroupMember;
import com.sauvir.Airport.domain.RideRequest;
import com.sauvir.Airport.repository.CabRepository;
import com.sauvir.Airport.repository.PassengerRepository;
import com.sauvir.Airport.repository.RideGroupMemberRepository;
import com.sauvir.Airport.repository.RideGroupRepository;
import com.sauvir.Airport.repository.RideRequestRepository;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantLock;
import org.springframework.stereotype.Service;

@Service
public class MatchingService {
    private final PassengerRepository passengerRepository;
    private final RideRequestRepository rideRequestRepository;
    private final RideGroupRepository rideGroupRepository;
    private final RideGroupMemberRepository rideGroupMemberRepository;
    private final CabRepository cabRepository;
    private final MatchingKeyService matchingKeyService;
    private final MatchingLockRegistry lockRegistry;
    private final DetourCalculator detourCalculator;
    private final PricingService pricingService;
    private final MatchingProperties properties;

    public MatchingService(
        PassengerRepository passengerRepository,
        RideRequestRepository rideRequestRepository,
        RideGroupRepository rideGroupRepository,
        RideGroupMemberRepository rideGroupMemberRepository,
        CabRepository cabRepository,
        MatchingKeyService matchingKeyService,
        MatchingLockRegistry lockRegistry,
        DetourCalculator detourCalculator,
        PricingService pricingService,
        MatchingProperties properties
    ) {
        this.passengerRepository = passengerRepository;
        this.rideRequestRepository = rideRequestRepository;
        this.rideGroupRepository = rideGroupRepository;
        this.rideGroupMemberRepository = rideGroupMemberRepository;
        this.cabRepository = cabRepository;
        this.matchingKeyService = matchingKeyService;
        this.lockRegistry = lockRegistry;
        this.detourCalculator = detourCalculator;
        this.pricingService = pricingService;
        this.properties = properties;
    }

    @Transactional
    public RideGroupMember createAndAssign(RideRequestCreateRequest request) {
        if (request.seats() > properties.maxSeats()) {
            throw new BadRequestException("Seat request exceeds cab capacity");
        }
        if (request.luggageUnits() > properties.maxLuggage()) {
            throw new BadRequestException("Luggage request exceeds cab capacity");
        }
        Passenger passenger = passengerRepository.findById(request.passengerId())
            .orElseThrow(() -> new NotFoundException("Passenger not found"));

        RideRequest rideRequest = new RideRequest();
        rideRequest.setPassenger(passenger);
        rideRequest.setOriginLat(request.originLat());
        rideRequest.setOriginLng(request.originLng());
        rideRequest.setDestLat(request.destLat());
        rideRequest.setDestLng(request.destLng());
        rideRequest.setSeats(request.seats());
        rideRequest.setLuggageUnits(request.luggageUnits());
        rideRequest.setDetourTolerance(request.detourTolerance());
        rideRequest.setPickupTime(request.pickupTime());
        rideRequest.setStatus(RequestStatus.PENDING);
        rideRequest.setCreatedAt(Instant.now());
        rideRequest.setUpdatedAt(Instant.now());
        rideRequest.setOriginZone(matchingKeyService.zoneFor(request.originLat(), request.originLng()));
        rideRequest.setDestZone(matchingKeyService.zoneFor(request.destLat(), request.destLng()));
        rideRequest.setTimeWindowStart(matchingKeyService.timeWindowStart(request.pickupTime()));
        rideRequestRepository.save(rideRequest);

        String bucketKey = matchingKeyService.bucketKey(
            rideRequest.getOriginZone(),
            rideRequest.getDestZone(),
            rideRequest.getTimeWindowStart()
        );
        ReentrantLock lock = lockRegistry.lockForKey(bucketKey);
        lock.lock();
        try {
            return assignToBestGroup(rideRequest);
        } finally {
            lock.unlock();
        }
    }

    private RideGroupMember assignToBestGroup(RideRequest rideRequest) {
        List<RideGroup> candidates = rideGroupRepository
            .findByStatusAndOriginZoneAndDestZoneAndTimeWindowStart(
                GroupStatus.OPEN,
                rideRequest.getOriginZone(),
                rideRequest.getDestZone(),
                rideRequest.getTimeWindowStart()
            );

        Optional<GroupScore> bestScore = candidates.stream()
            .map(group -> scoreGroup(group, rideRequest))
            .filter(Optional::isPresent)
            .map(Optional::get)
            .min(Comparator.comparingDouble(GroupScore::totalDeviation));

        RideGroup group = bestScore.map(GroupScore::group).orElseGet(() -> createNewGroup(rideRequest));
        return addMemberToGroup(group, rideRequest);
    }

    private Optional<GroupScore> scoreGroup(RideGroup group, RideRequest candidate) {
        List<RideGroupMember> members = rideGroupMemberRepository.findMembersWithRequest(group.getId());
        int seatUsage = members.stream().mapToInt(m -> m.getRideRequest().getSeats()).sum();
        int luggageUsage = members.stream().mapToInt(m -> m.getRideRequest().getLuggageUnits()).sum();
        if (seatUsage + candidate.getSeats() > group.getCab().getSeatCapacity()) {
            return Optional.empty();
        }
        if (luggageUsage + candidate.getLuggageUnits() > group.getCab().getLuggageCapacity()) {
            return Optional.empty();
        }

        List<RideRequest> allRequests = new ArrayList<>();
        members.forEach(member -> allRequests.add(member.getRideRequest()));
        allRequests.add(candidate);

        double totalDeviation = 0;
        for (RideRequest request : allRequests) {
            double detour = detourRatioFor(request, allRequests);
            if (detour > request.getDetourTolerance()) {
                return Optional.empty();
            }
            totalDeviation += detour;
        }
        return Optional.of(new GroupScore(group, totalDeviation));
    }

    private double detourRatioFor(RideRequest request, List<RideRequest> allRequests) {
        List<RideRequest> others = new ArrayList<>(allRequests);
        others.remove(request);
        return detourCalculator.detourRatio(others, request);
    }

    private RideGroup createNewGroup(RideRequest rideRequest) {
        Cab cab = new Cab();
        cab.setSeatCapacity(properties.maxSeats());
        cab.setLuggageCapacity(properties.maxLuggage());
        cabRepository.save(cab);

        RideGroup group = new RideGroup();
        group.setCab(cab);
        group.setOriginZone(rideRequest.getOriginZone());
        group.setDestZone(rideRequest.getDestZone());
        group.setTimeWindowStart(rideRequest.getTimeWindowStart());
        group.setTotalSeats(0);
        group.setTotalLuggage(0);
        group.setStatus(GroupStatus.OPEN);
        group.setCreatedAt(Instant.now());
        group.setUpdatedAt(Instant.now());
        return rideGroupRepository.save(group);
    }

    private RideGroupMember addMemberToGroup(RideGroup group, RideRequest rideRequest) {
        List<RideGroupMember> existingMembers = rideGroupMemberRepository.findMembersWithRequest(group.getId());
        List<RideRequest> allRequests = new ArrayList<>();
        existingMembers.forEach(member -> allRequests.add(member.getRideRequest()));
        allRequests.add(rideRequest);

        for (RideGroupMember member : existingMembers) {
            double detour = detourRatioFor(member.getRideRequest(), allRequests);
            member.setDetourRatio(detour);
            member.setFare(pricingService.calculateFare(
                detourCalculator.directDistanceKm(member.getRideRequest()),
                allRequests.size()
            ));
        }
        rideGroupMemberRepository.saveAll(existingMembers);

        RideGroupMember newMember = new RideGroupMember();
        newMember.setRideGroup(group);
        newMember.setRideRequest(rideRequest);
        newMember.setRouteOrder(existingMembers.size() + 1);
        newMember.setDetourRatio(detourRatioFor(rideRequest, allRequests));
        newMember.setFare(pricingService.calculateFare(
            detourCalculator.directDistanceKm(rideRequest),
            allRequests.size()
        ));
        newMember.setCreatedAt(Instant.now());
        rideGroupMemberRepository.save(newMember);

        rideRequest.setStatus(RequestStatus.ASSIGNED);
        rideRequest.setUpdatedAt(Instant.now());
        rideRequestRepository.save(rideRequest);

        int seats = existingMembers.stream().mapToInt(m -> m.getRideRequest().getSeats()).sum() + rideRequest.getSeats();
        int luggage = existingMembers.stream().mapToInt(m -> m.getRideRequest().getLuggageUnits()).sum()
            + rideRequest.getLuggageUnits();
        group.setTotalSeats(seats);
        group.setTotalLuggage(luggage);
        group.setUpdatedAt(Instant.now());
        rideGroupRepository.save(group);

        return newMember;
    }

    private record GroupScore(RideGroup group, double totalDeviation) {
    }
}
