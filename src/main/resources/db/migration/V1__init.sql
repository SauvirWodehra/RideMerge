create table passengers (
    id bigserial primary key,
    name varchar(100) not null
);

create table cabs (
    id bigserial primary key,
    seat_capacity int not null,
    luggage_capacity int not null
);

create table ride_requests (
    id bigserial primary key,
    passenger_id bigint not null references passengers(id),
    origin_lat double precision not null,
    origin_lng double precision not null,
    dest_lat double precision not null,
    dest_lng double precision not null,
    seats int not null,
    luggage_units int not null,
    detour_tolerance double precision not null,
    origin_zone varchar(50) not null,
    dest_zone varchar(50) not null,
    pickup_time timestamptz not null,
    time_window_start timestamptz not null,
    status varchar(20) not null,
    created_at timestamptz not null,
    updated_at timestamptz not null,
    version bigint not null
);

create table ride_groups (
    id bigserial primary key,
    cab_id bigint not null references cabs(id),
    origin_zone varchar(50) not null,
    dest_zone varchar(50) not null,
    time_window_start timestamptz not null,
    total_seats int not null,
    total_luggage int not null,
    status varchar(20) not null,
    created_at timestamptz not null,
    updated_at timestamptz not null,
    version bigint not null
);

create table ride_group_members (
    id bigserial primary key,
    ride_group_id bigint not null references ride_groups(id),
    ride_request_id bigint not null references ride_requests(id),
    route_order int not null,
    detour_ratio double precision not null,
    fare numeric(10, 2) not null,
    created_at timestamptz not null
);

create index idx_requests_status_zone_window
    on ride_requests(status, origin_zone, dest_zone, time_window_start);

create index idx_groups_zone_window
    on ride_groups(status, origin_zone, dest_zone, time_window_start);

create index idx_group_members_group
    on ride_group_members(ride_group_id);

create index idx_group_members_request
    on ride_group_members(ride_request_id);
