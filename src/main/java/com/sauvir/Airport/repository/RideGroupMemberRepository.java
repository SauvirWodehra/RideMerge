package com.sauvir.Airport.repository;

import com.sauvir.Airport.domain.RideGroupMember;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RideGroupMemberRepository extends JpaRepository<RideGroupMember, Long> {
    @Query("""
        select m from RideGroupMember m
        join fetch m.rideRequest r
        join fetch r.passenger p
        where m.rideGroup.id = :groupId
        """)
    List<RideGroupMember> findMembersWithRequest(@Param("groupId") Long groupId);

    @Query("""
        select m from RideGroupMember m
        join fetch m.rideGroup g
        join fetch m.rideRequest r
        where r.id = :requestId
        """)
    List<RideGroupMember> findByRideRequestId(@Param("requestId") Long requestId);
}
