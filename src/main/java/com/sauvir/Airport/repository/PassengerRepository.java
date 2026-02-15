package com.sauvir.Airport.repository;

import com.sauvir.Airport.domain.Passenger;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PassengerRepository extends JpaRepository<Passenger, Long> {
}
