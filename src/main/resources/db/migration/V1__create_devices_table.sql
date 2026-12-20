CREATE TABLE devices (
    id            UUID         PRIMARY KEY,
    name          VARCHAR(255) NOT NULL,
    brand         VARCHAR(255) NOT NULL,
    state         VARCHAR(20)  NOT NULL,
    creation_time TIMESTAMPTZ  NOT NULL,
    CONSTRAINT devices_state_check CHECK (state IN ('AVAILABLE', 'IN_USE', 'INACTIVE'))
);

-- creation_time and id are included because listings are sorted by them
CREATE INDEX devices_brand_idx ON devices (brand, creation_time, id);
CREATE INDEX devices_state_idx ON devices (state, creation_time, id);
CREATE INDEX devices_creation_time_idx ON devices (creation_time, id);
