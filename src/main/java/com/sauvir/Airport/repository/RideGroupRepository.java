package com.sauvir.Airport.repository;

import com.sauvir.Airport.domain.GroupStatus;
import com.sauvir.Airport.domain.RideGroup;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RideGroupRepository extends JpaRepository<RideGroup, Long> {
    List<RideGroup> findByStatusAndOriginZoneAndDestZoneAndTimeWindowStart(
        GroupStatus status,
        String originZone,
        String destZone,
        Instant timeWindowStart
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select g from RideGroup g where g.id = :id")
    Optional<RideGroup> findByIdForUpdate(@Param("id") Long id);

    @Query("select g from RideGroup g join fetch g.cab where g.id = :id")
    Optional<RideGroup> findByIdWithCab(@Param("id") Long id);
}
