package com.sauvir.Airport.api;

import com.sauvir.Airport.domain.RideGroup;
import com.sauvir.Airport.domain.RideGroupMember;
import com.sauvir.Airport.repository.RideGroupMemberRepository;
import com.sauvir.Airport.repository.RideGroupRepository;
import com.sauvir.Airport.service.NotFoundException;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/groups")
public class RideGroupController {
    private final RideGroupRepository rideGroupRepository;
    private final RideGroupMemberRepository rideGroupMemberRepository;

    public RideGroupController(
        RideGroupRepository rideGroupRepository,
        RideGroupMemberRepository rideGroupMemberRepository
    ) {
        this.rideGroupRepository = rideGroupRepository;
        this.rideGroupMemberRepository = rideGroupMemberRepository;
    }

    @GetMapping("/{id}")
    public GroupDetailsResponse getGroup(@PathVariable("id") Long id) {
        RideGroup group = rideGroupRepository.findByIdWithCab(id)
            .orElseThrow(() -> new NotFoundException("Ride group not found"));
        List<RideGroupMember> members = rideGroupMemberRepository.findMembersWithRequest(group.getId());
        List<GroupDetailsResponse.GroupMemberResponse> memberResponses = members.stream()
            .map(member -> new GroupDetailsResponse.GroupMemberResponse(
                member.getRideRequest().getId(),
                member.getRideRequest().getPassenger().getId(),
                member.getDetourRatio(),
                member.getFare()
            ))
            .toList();
        return new GroupDetailsResponse(
            group.getId(),
            group.getStatus().name(),
            group.getCab().getId(),
            group.getTotalSeats(),
            group.getTotalLuggage(),
            group.getTimeWindowStart(),
            memberResponses
        );
    }
}
