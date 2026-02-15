package com.sauvir.Airport.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "ride_requests")
@Getter
@Setter
public class RideRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "passenger_id")
    private Passenger passenger;

    @Column(name = "origin_lat")
    private double originLat;

    @Column(name = "origin_lng")
    private double originLng;

    @Column(name = "dest_lat")
    private double destLat;

    @Column(name = "dest_lng")
    private double destLng;

    private int seats;
    @Column(name = "luggage_units")
    private int luggageUnits;

    @Column(name = "detour_tolerance")
    private double detourTolerance;

    @Column(name = "origin_zone")
    private String originZone;

    @Column(name = "dest_zone")
    private String destZone;

    @Column(name = "pickup_time")
    private Instant pickupTime;

    @Column(name = "time_window_start")
    private Instant timeWindowStart;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RequestStatus status;

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @Version
    private long version;
}
