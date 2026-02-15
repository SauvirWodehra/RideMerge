package com.sauvir.Airport.service;

import com.sauvir.Airport.domain.RideRequest;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class DetourCalculator {
    private final DistanceService distanceService;

    public DetourCalculator(DistanceService distanceService) {
        this.distanceService = distanceService;
    }

    public double directDistanceKm(RideRequest request) {
        return distanceService.distanceKm(
            request.getOriginLat(),
            request.getOriginLng(),
            request.getDestLat(),
            request.getDestLng()
        );
    }

    public double estimatedSharedDistanceKm(List<RideRequest> members, RideRequest candidate) {
        double avgOriginLat = 0;
        double avgOriginLng = 0;
        double avgDestLat = 0;
        double avgDestLng = 0;
        int count = members.size() + 1;
        for (RideRequest member : members) {
            avgOriginLat += member.getOriginLat();
            avgOriginLng += member.getOriginLng();
            avgDestLat += member.getDestLat();
            avgDestLng += member.getDestLng();
        }
        avgOriginLat += candidate.getOriginLat();
        avgOriginLng += candidate.getOriginLng();
        avgDestLat += candidate.getDestLat();
        avgDestLng += candidate.getDestLng();

        avgOriginLat /= count;
        avgOriginLng /= count;
        avgDestLat /= count;
        avgDestLng /= count;

        return distanceService.distanceKm(candidate.getOriginLat(), candidate.getOriginLng(), avgOriginLat, avgOriginLng)
            + distanceService.distanceKm(avgOriginLat, avgOriginLng, avgDestLat, avgDestLng)
            + distanceService.distanceKm(avgDestLat, avgDestLng, candidate.getDestLat(), candidate.getDestLng());
    }

    public double detourRatio(List<RideRequest> members, RideRequest candidate) {
        double direct = directDistanceKm(candidate);
        if (direct <= 0.001) {
            return 0;
        }
        double shared = estimatedSharedDistanceKm(members, candidate);
        return Math.max(0, (shared - direct) / direct);
    }
}
