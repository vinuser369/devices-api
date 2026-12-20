-- Detects when two requests change the same device at the same time
ALTER TABLE devices ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
