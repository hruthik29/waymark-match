CREATE TABLE provider (
    id                 uuid PRIMARY KEY,
    display_name       text    NOT NULL,
    specialties        text[]  NOT NULL,
    approaches         text[]  NOT NULL,
    languages          text[]  NOT NULL,
    formats            text[]  NOT NULL,
    accepted_insurance text[]  NOT NULL,
    license_regions    text[]  NOT NULL,
    fee                integer NOT NULL CHECK (fee >= 0),
    accepting_clients  boolean NOT NULL
);

CREATE TABLE provider_availability (
    provider_id  uuid     NOT NULL REFERENCES provider (id) ON DELETE CASCADE,
    day          smallint NOT NULL CHECK (day BETWEEN 1 AND 7),
    start_minute integer  NOT NULL CHECK (start_minute >= 0),
    end_minute   integer  NOT NULL CHECK (end_minute <= 1440),
    PRIMARY KEY (provider_id, day, start_minute, end_minute),
    CHECK (start_minute < end_minute)
);
