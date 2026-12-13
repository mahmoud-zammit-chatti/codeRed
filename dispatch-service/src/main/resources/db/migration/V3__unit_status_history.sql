CREATE TABLE unit_status_change
(
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    unit_id    UUID NOT NULL REFERENCES unit (id),
    actor      varchar(255) NOT NULL,
    old_status varchar NOT NULL CHECK (old_status IN ('READY', 'ASSIGNED', 'OUT_OF_SERVICE')),
    new_status varchar NOT NULL CHECK (new_status IN ('READY', 'ASSIGNED', 'OUT_OF_SERVICE')),
    changed_at timestamp with time zone NOT NULL,
    reason     text,
    CONSTRAINT unit_status_change_non_noop CHECK (old_status <> new_status)
);

CREATE INDEX unit_status_change_unit_id_changed_at_idx ON unit_status_change (unit_id, changed_at);
