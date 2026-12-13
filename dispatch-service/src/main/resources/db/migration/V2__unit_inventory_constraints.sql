ALTER TABLE unit
    ALTER COLUMN incident_id DROP NOT NULL;

ALTER TABLE unit
    ALTER COLUMN station_id SET NOT NULL;

ALTER TABLE unit
    ADD CONSTRAINT unit_unit_code_unique UNIQUE (unit_code);