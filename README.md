# Smart Airport Ride Pooling Backend

This project implements a backend system to pool airport rides while respecting seat/luggage constraints, detour tolerances, and performance requirements. It includes matching, pricing, cancellation handling, and a full database schema with migrations.

## Tech Stack
- Java 25
- Spring Boot 4
- Spring Web, Spring Data JPA, Validation
- PostgreSQL
- Flyway (migrations)
- springdoc-openapi (Swagger)

## Assumptions
- Detour tolerance is provided as a ratio (0.25 = 25% maximum detour).
- Pickup requests are matched within a fixed time window (15 minutes by default).
- Zones are derived by rounding lat/lng to 2 decimals to keep matching fast.
- Matching is heuristic (greedy best-fit) for low latency.

## Setup
1. Create a PostgreSQL database and user:
   ```sql
   create database airport;
   create user airport with encrypted password 'airport';
   grant all privileges on database airport to airport;
   ```
2. Update `src/main/resources/application.properties` if needed.
3. Run the app:
   ```bash
   ./mvnw spring-boot:run
   ```
4. Swagger UI: `http://localhost:8080/swagger-ui.html`

## API Summary
- `POST /api/requests` create a ride request and assign a cab.
- `GET /api/requests/{id}` get request details.
- `POST /api/requests/{id}/cancel` cancel a request.
- `GET /api/groups/{id}` view pooled group details.

Example request:
```json
{
  "passengerId": 1,
  "originLat": 19.0896,
  "originLng": 72.8656,
  "destLat": 18.9750,
  "destLng": 72.8258,
  "seats": 1,
  "luggageUnits": 1,
  "detourTolerance": 0.25,
  "pickupTime": "2026-02-15T10:15:00Z"
}
```

## DSA Approach + Complexity
Matching uses a greedy best-fit heuristic:
- Candidates are filtered by zone + time window.
- Each candidate group is checked for seat/luggage capacity and detour tolerance for all passengers.
- The group with the minimum total detour score is chosen.

Complexity per request:
- Let `k` be number of candidate groups, `m` average group size.
- Detour check is `O(k * m)` for scoring and validation.
- This keeps latency low for real-time matching.

## Concurrency Handling Strategy
- Per-bucket `ReentrantLock` (origin zone + destination zone + time window) prevents conflicting assignments.
- Database transactions with optimistic locking prevent race conditions.
- Pessimistic locks are used when canceling to avoid double updates.

## Database Schema + Indexing
Flyway migrations create:
- `passengers`, `cabs`, `ride_requests`, `ride_groups`, `ride_group_members`
- Indexes on `(status, origin_zone, dest_zone, time_window_start)` for fast matching.

## Dynamic Pricing Formula
```
fare = (baseFare + distanceKm * perKmRate) * surgeMultiplier * (1 - poolingDiscount)
```
Pooling discount increases with group size (capped to keep fares realistic).

## High-Level Architecture (HLD)
```mermaid
flowchart LR
    Client --> API[Spring REST API]
    API --> Match[Matching Service]
    Match --> Pricing[Pricing Service]
    Match --> DB[(PostgreSQL)]
    API --> DB
```

## Low-Level Design (LLD)
```mermaid
classDiagram
    class RideRequest {
        +Long id
        +double originLat
        +double destLat
        +double detourTolerance
        +RequestStatus status
    }
    class RideGroup {
        +Long id
        +GroupStatus status
        +int totalSeats
    }
    class RideGroupMember {
        +Long id
        +double detourRatio
        +BigDecimal fare
    }
    class MatchingService {
        +createAndAssign()
    }
    RideGroup "1" --> "many" RideGroupMember
    RideRequest "1" --> "1" RideGroupMember
    MatchingService --> RideGroup
    MatchingService --> RideRequest
```

## Sample Data
Flyway migration `V2__seed_data.sql` inserts sample passengers.

## Notes on Performance Targets
- Zone bucketing limits candidate search.
- Indexing reduces DB lookup time.
- Matching is linear over candidate groups, keeping response time low.

## Running Tests
```bash
./mvnw test
```
