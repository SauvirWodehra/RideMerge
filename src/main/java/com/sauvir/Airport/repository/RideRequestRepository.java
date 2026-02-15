package com.sauvir.Airport.repository;

import com.sauvir.Airport.domain.RequestStatus;
import com.sauvir.Airport.domain.RideRequest;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RideRequestRepository extends JpaRepository<RideRequest, Long> {
    List<RideRequest> findByStatus(RequestStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from RideRequest r where r.id = :id")
    Optional<RideRequest> findByIdForUpdate(@Param("id") Long id);

    @Query("select r from RideRequest r join fetch r.passenger where r.id = :id")
    Optional<RideRequest> findByIdWithPassenger(@Param("id") Long id);
}
