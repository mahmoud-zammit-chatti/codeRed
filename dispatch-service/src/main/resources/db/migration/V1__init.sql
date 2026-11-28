
CREATE TABLE dispatch(
    id UUID primary key DEFAULT gen_random_uuid(),
    incident_id UUID NOT NULL UNIQUE,
    status varchar NOT NULL check(status in ('IN_PROGRESS','COMPLETED','CANCELLED')),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by UUID NOT NULL UNIQUE,
    cancelledAt TIMESTAMP,
    completedAt TIMESTAMP,
    cancellationReason varchar
);

CREATE TABLE station(
    id UUID primary key DEFAULT gen_random_uuid(),
    name varchar NOT NULL,
    latitude float not null,
    longitude float not null,
    status varchar not null check(status in ('OP','NO_OP'))
);

CREATE TABLE unit
(
    id          UUID primary key DEFAULT gen_random_uuid(),
    incident_id UUID NOT NULL UNIQUE,
    station_id  UUID references station (id),
    unit_code   varchar(255) NOT NULL,
    unit_type   varchar      NOT NULL check (unit_type in ('POLICE', 'PARAMEDIC', 'FIREFIGHTER')),
    unit_status varchar      not null check (unit_status in ('READY', 'ASSIGNED', 'OUT_OF_SERVICE'))
);